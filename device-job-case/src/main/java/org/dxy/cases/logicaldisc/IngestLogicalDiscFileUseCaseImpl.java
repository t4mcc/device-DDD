package org.dxy.cases.logicaldisc;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.event.DomainEvent;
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
 * 文件入盘：先按 fileId 幂等，再由桶名解析策略，把文件块按顺序分配到该策略的逻辑盘。
 * 文件块允许跨逻辑盘：当前盘放不下的前缀块进入下一张逻辑盘，直到全部块分配完成。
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
    public void ingest(FileDto message) {
        ParsedFile parsed = parse(message);
        log.info("[逻辑盘] 收到文件 | fileId={}, size={}, blocks={}",
                parsed.fileId(), parsed.fileSize(), parsed.blocks().size());

        FileId fileId = FileId.builder().value(parsed.fileId()).build();
        File existingFile = fileRepository.findById(fileId).orElse(null);
        if (existingFile != null) {
            List<FileBlock> existingBlocks = fileRepository.findBlocksByFileId(fileId);
            if (existingFile.sameContent(parsed.fileSize(), parsed.filePath())
                    && sameBlocks(existingBlocks, parsed.blocks())) {
                log.info("[逻辑盘] 幂等命中 | fileId={}", parsed.fileId());
                return;
            }
            throw new LogicalDiscValidationException("同一文件ID收到不同内容: " + parsed.fileId());
        }

        OperationStrategy strategy = resolveStrategy(message);
        List<FileBlock> pending = newBlocks(fileId, parsed.blocks());
        List<FileBlock> allocated = new ArrayList<>();
        List<LogicalDisc> changed = new ArrayList<>();
        boolean crossDisc = false;
        LogicalDisc open = logicalDiscRepository.findOpenForUpdate(strategy.getStrategyId()).orElse(null);

        // 文件块允许跨逻辑盘：每轮只分配当前盘容纳得下的前缀块，剩余块继续进入后续逻辑盘
        while (!pending.isEmpty()) {
            if (open == null) {
                open = LogicalDisc.open(nextLogicalDiscId(),
                        LogicalDiscSpec.of(strategy.getStrategyId(), strategy.targetCapacityBytes()));
            }
            long availableBytes = open.getCapacityBytes() - open.getUsedBytes();
            LogicalDiscAllocation allocation = allocationService.allocate(
                    open.getLogicalDiscId(), open.getUsedBytes(), availableBytes, pending);

            if (allocation.allocatedBlocks().isEmpty()) {
                if (open.getUsedBytes() == 0) {
                    throw new LogicalDiscValidationException(
                            "文件块超过逻辑盘容量: " + pending.get(0).getBlockId().value());
                }
                open.seal();
                logicalDiscRepository.save(open);
                changed.add(open);
                open = null;
                continue;
            }

            long segmentBytes = allocation.allocatedBlocks().stream()
                    .mapToLong(block -> block.getBlockSize().value())
                    .sum();
            open.addFile(segmentBytes, allocation.occupiedBytes());
            allocated.addAll(allocation.allocatedBlocks());
            pending = allocation.remainingBlocks();

            if (pending.isEmpty()) {
                logicalDiscRepository.save(open);
                changed.add(open);
            } else {
                // 当前盘放不下剩余块，文件必须进入下一张逻辑盘，即跨盘文件
                crossDisc = true;
                open.seal();
                logicalDiscRepository.save(open);
                changed.add(open);
                open = null;
            }
        }

        File file = File.create(fileId, parsed.fileSize(), parsed.filePath(), crossDisc);
        fileRepository.save(file, allocated);
        publishAfterCommit(changed);
        log.info("[逻辑盘] 文件已入盘 | fileId={}, logicalDiscs={}, blocks={}",
                file.getFileId().value(), changed.size(), allocated.size());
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
        Bucket bucket = bucketRepository.findByName(name)
                .orElseThrow(() -> new LogicalDiscValidationException("文件桶不存在: " + bucketName));
        OperationStrategy strategy = strategyRepository.findByBucketId(bucket.getBucketId())
                .orElseThrow(() -> new LogicalDiscValidationException(
                        "文件桶尚未配置策略: " + bucketName));
        return strategyRepository.findByIdForUpdate(strategy.getStrategyId())
                .orElseThrow(() -> new LogicalDiscValidationException(
                        "策略不存在: " + strategy.getStrategyId().value()));
    }

    private LogicalDiscId nextLogicalDiscId() {
        return LogicalDiscId.builder().value(idGenerator.generateId()).build();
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
        for (int i = 0; i < existingBlocks.size(); i++) {
            FileBlock existing = existingBlocks.get(i);
            ParsedBlock parsed = parsedBlocks.get(i);
            if (!existing.getBlockId().equals(parsed.blockId())
                    || !existing.sameContent(parsed.blockSize(), parsed.blockPath())) {
                return false;
            }
        }
        return true;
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

    private record ParsedBlock(FileBlockId blockId, long blockSize, String blockPath) {

        private ParsedBlock {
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
