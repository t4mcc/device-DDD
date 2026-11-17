package org.dxy.cases.logicaldisc;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.exception.FileArchiveConflictException;
import org.dxy.domain.model.aggregate.File;
import org.dxy.domain.model.aggregate.Bucket;
import org.dxy.domain.model.aggregate.LogicalDisc;
import org.dxy.domain.model.aggregate.OperationStrategy;
import org.dxy.domain.model.entity.FileBlock;
import org.dxy.domain.model.vo.BlockSize;
import org.dxy.domain.model.vo.BucketName;
import org.dxy.domain.model.vo.LogicalDiscSpec;
import org.dxy.domain.model.vo.id.FileBlockId;
import org.dxy.domain.model.vo.id.FileId;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.port.repository.BucketRepository;
import org.dxy.domain.port.repository.FileRepository;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.domain.port.repository.LogicalDiscRepository;
import org.dxy.domain.port.repository.OperationStrategyRepository;
import org.dxy.domain.service.LogicalDiscAllocation;
import org.dxy.domain.service.LogicalDiscAllocationContext;
import org.dxy.domain.service.LogicalDiscAllocationService;
import org.dxy.type.dto.logicaldisc.FileBlockDto;
import org.dxy.type.dto.logicaldisc.FileDto;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 文件入盘：先按 fileId 幂等，再由桶名解析策略，按盘 ID 和原始块顺序填充当前 OPEN 盘。
 * 放不下下一完整块时封盘；全部变更盘（含仅封盘的旧盘）与文件块在同一事务中保存。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class IngestLogicalDiscFileUseCaseImpl implements IngestLogicalDiscFileUseCase {

    private final LogicalDiscRepository logicalDiscRepository;
    private final FileRepository fileRepository;
    private final BucketRepository bucketRepository;
    private final OperationStrategyRepository strategyRepository;
    private final LogicalDiscAllocationService allocationService;
    private final IdGenerator idGenerator;
    private final EventBus eventBus;

    @Override
    @Transactional
    public void ingest(FileDto fileDto) {
        ParsedFile parsed = parse(fileDto);
        log.info("[逻辑盘] 收到文件 | fileId={}, size={}, blocks={}",
                parsed.fileId(), parsed.fileSize(), parsed.blocks().size());

        FileId fileId = FileId.builder().value(parsed.fileId()).build();
        // 先锁定策略，覆盖文件记录尚不存在时同一 fileId 的并发首次归档。
        OperationStrategy strategy = resolveStrategy(fileDto);
        File existingFile = fileRepository.getByIdForUpdate(fileId).orElse(null);
        if (existingFile != null) {
            List<FileBlock> existingBlocks = fileRepository.listBlocksByFileId(fileId);
            if (existingFile.sameContent(parsed.fileSize(), parsed.filePath())
                    && sameBlocks(existingBlocks, parsed.blocks())) {
                log.info("[逻辑盘] 幂等命中 | fileId={}", parsed.fileId());
                return;
            }
            throw new FileArchiveConflictException("同一文件ID收到不同内容: " + parsed.fileId());
        }

        List<FileBlock> blocks = newBlocks(fileId, parsed.blocks());
        // 领域服务决定分配规则；应用层只提供锁定上下文并负责持久化。
        LogicalDiscAllocation allocation = allocationService.allocate(new IngestAllocationContext(strategy), blocks);

        for (LogicalDisc disc : allocation.changedDiscs()) {
            logicalDiscRepository.save(disc);
        }
        File file = File.create(fileId, parsed.fileSize(), parsed.filePath(), allocation.crossDisc());
        fileRepository.save(file, allocation.blocks());
        publishAfterCommit(allocation.changedDiscs());
        log.info("[逻辑盘] 文件已入盘 | fileId={}, logicalDiscs={}, blocks={}",
                file.getFileId().value(), allocation.usedDiscs().size(), allocation.blocks().size());
    }

    /**
     * 文件按桶路由：bucketName -> Bucket -> 该桶绑定的策略。
     * 同时锁定策略行，与策略配置更新互斥，保证“产生逻辑盘后冻结配置”没有竞态。
     */
    private OperationStrategy resolveStrategy(FileDto message) {
        String bucketName = message.bucketName();
        if (bucketName == null || bucketName.isBlank()) {
            throw new LogicalDiscValidationException("文件消息必须携带桶名");
        }
        BucketName name;
        try {
            name = BucketName.of(bucketName);
        } catch (IllegalArgumentException ex) {
            throw new LogicalDiscValidationException(ex.getMessage(), ex);
        }
        Bucket bucket = bucketRepository.getOneByName(name);
        if (bucket == null) {
            throw new LogicalDiscValidationException("文件桶不存在: " + bucketName);
        }
        OperationStrategy strategy = strategyRepository.getOneByBucketId(bucket.getBucketId())
                .orElseThrow(() -> new LogicalDiscValidationException(
                        "文件桶尚未配置策略: " + bucketName));
        return strategyRepository.getByIdForUpdate(strategy.getStrategyId())
                .orElseThrow(() -> new LogicalDiscValidationException(
                        "策略不存在: " + strategy.getStrategyId().value()));
    }

    private LogicalDiscId nextLogicalDiscId() {
        return LogicalDiscId.builder().value(idGenerator.generateId()).build();
    }

    /**
     * 应用层提供的分配上下文：负责加载候选盘、创建新盘对象，不负责保存。
     */
    private class IngestAllocationContext implements LogicalDiscAllocationContext {

        private final OperationStrategy strategy;
        private final LogicalDiscSpec spec;
        private boolean loaded;
        private List<LogicalDisc> candidates;

        private IngestAllocationContext(OperationStrategy strategy) {
            this.strategy = strategy;
            this.spec = LogicalDiscSpec.of(strategy.getStrategyId(), strategy.targetCapacityBytes());
        }

        @Override
        public List<LogicalDisc> candidates() {
            if (!loaded) {
                loaded = true;
                candidates = logicalDiscRepository.listOpenForUpdate(strategy.getStrategyId());
            }
            return candidates;
        }

        @Override
        public long newDiscCapacityBytes() {
            return spec.capacityBytes();
        }

        @Override
        public LogicalDisc createNext() {
            return LogicalDisc.open(nextLogicalDiscId(), spec);
        }
    }

    private List<FileBlock> newBlocks(FileId fileId, List<ParsedBlock> parsedBlocks) {
        return parsedBlocks.stream()
                .map(block -> new FileBlock(block.blockId(), null, fileId,
                        BlockSize.of(block.blockSize()), block.blockPath()))
                .toList();
    }

    private ParsedFile parse(FileDto message) {
        if (message == null) {
            throw new LogicalDiscValidationException("文件消息不能为空");
        }
        try {
            if (message.fileId() == null) {
                throw new IllegalArgumentException("文件ID不能为空");
            }
            if (message.fileSize() <= 0) {
                throw new IllegalArgumentException("文件大小必须大于0: " + message.fileId());
            }
            if (message.filePath() == null || message.filePath().isBlank()) {
                throw new IllegalArgumentException("文件路径不能为空: " + message.fileId());
            }
            if (message.chunks() == null || message.chunks().isEmpty()) {
                throw new IllegalArgumentException("文件块列表不能为空: " + message.fileId());
            }
            List<ParsedBlock> blocks = message.chunks().stream()
                    .map(this::toParsedBlock)
                    .toList();
            Set<Long> blockIds = new HashSet<>();
            long total = 0L;
            for (ParsedBlock block : blocks) {
                if (!blockIds.add(block.blockId().value())) {
                    throw new IllegalArgumentException("文件块ID重复: " + block.blockId().value());
                }
                try {
                    total = Math.addExact(total, block.blockSize());
                } catch (ArithmeticException ex) {
                    throw new IllegalArgumentException("文件块大小总和溢出: " + message.fileId(), ex);
                }
            }
            if (total != message.fileSize()) {
                throw new IllegalArgumentException("文件块大小之和与文件大小不一致: " + message.fileId());
            }
            return new ParsedFile(message.fileId(), message.fileSize(), message.filePath(), blocks);
        } catch (IllegalArgumentException ex) {
            throw new LogicalDiscValidationException(ex.getMessage(), ex);
        }
    }

    private ParsedBlock toParsedBlock(FileBlockDto chunk) {
        if (chunk == null) {
            throw new IllegalArgumentException("文件块不能为空");
        }
        return new ParsedBlock(FileBlockId.builder().value(chunk.chunkId()).build(),
                chunk.chunkSize(), chunk.chunkPath());
    }

    private boolean sameBlocks(List<FileBlock> existingBlocks, List<ParsedBlock> parsedBlocks) {
        if (existingBlocks.size() != parsedBlocks.size()) {
            return false;
        }
        return sameBlockContent(existingBlocks.stream()
                        .collect(java.util.stream.Collectors.toMap(FileBlock::getBlockId, block -> block)),
                parsedBlocks.stream()
                        .collect(java.util.stream.Collectors.toMap(ParsedBlock::blockId, block -> block)));
    }

    static boolean sameBlockContent(java.util.Map<FileBlockId, FileBlock> existingById,
                                    java.util.Map<FileBlockId, ParsedBlock> parsedById) {
        if (!existingById.keySet().equals(parsedById.keySet())) {
            return false;
        }
        return parsedById.entrySet().stream().allMatch(entry -> {
            FileBlock existing = existingById.get(entry.getKey());
            ParsedBlock parsed = entry.getValue();
            return existing.sameContent(parsed.blockSize(), parsed.blockPath());
        });
    }

    private void publishAfterCommit(List<LogicalDisc> logicalDiscs) {
        List<DomainEvent> events = new ArrayList<>();
        for (LogicalDisc logicalDisc : logicalDiscs) {
            events.addAll(logicalDisc.pullEvents());
        }
        if (events.isEmpty()) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    events.forEach(eventBus::post);
                }
            });
        } else {
            events.forEach(eventBus::post);
        }
    }

    private record ParsedFile(Long fileId, long fileSize, String filePath, List<ParsedBlock> blocks) {
    }

    public record ParsedBlock(FileBlockId blockId, long blockSize, String blockPath) {

        public ParsedBlock {
            if (blockId == null || blockId.value() == null) {
                throw new IllegalArgumentException("文件块ID不能为空");
            }
            if (blockSize <= 0) {
                throw new IllegalArgumentException("文件块大小必须大于0: " + blockId.value());
            }
            if (blockPath == null || blockPath.isBlank()) {
                throw new IllegalArgumentException("文件块路径不能为空: " + blockId.value());
            }
        }
    }
}
