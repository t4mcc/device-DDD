package org.dxy.cases.logicaldisc;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.File;
import org.dxy.domain.model.aggregate.LogicalDisc;
import org.dxy.domain.model.aggregate.OperationStrategy;
import org.dxy.domain.model.entity.FileBlock;
import org.dxy.domain.model.vo.id.FileBlockId;
import org.dxy.domain.model.vo.id.FileId;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.model.vo.id.StrategyId;
import org.dxy.domain.port.repository.FileRepository;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.domain.port.repository.LogicalDiscRepository;
import org.dxy.domain.port.repository.OperationStrategyRepository;
import org.dxy.domain.service.LogicalDiscAllocation;
import org.dxy.domain.service.LogicalDiscAllocationService;
import org.dxy.type.dto.logicaldisc.LogicalDiscFileChunkMessage;
import org.dxy.type.dto.logicaldisc.LogicalDiscFileMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 文件入盘：先按 fileId 幂等，再按容量追加到当前 OPEN 逻辑盘；装不下时封盘并开新盘。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class IngestLogicalDiscFileUseCaseImpl implements IngestLogicalDiscFileUseCase {

    private final LogicalDiscRepository logicalDiscRepository;
    private final FileRepository fileRepository;
    private final OperationStrategyRepository strategyRepository;
    private final LogicalDiscAllocationService allocationService;
    private final LogicalDiscCapacityPolicy capacityPolicy;
    private final IdGenerator idGenerator;
    private final EventBus eventBus;

    @Value("${device-job.strategy.enabled:true}")
    private boolean strategyEnabled;

    @Override
    @Transactional
    public void ingest(LogicalDiscFileMessage message) {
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
        long capacityBytes = strategy != null ? strategy.targetCapacityBytes() : capacityPolicy.capacityBytes();
        if (parsed.fileSize() > capacityBytes) {
            throw new LogicalDiscValidationException("文件超过逻辑盘容量: " + parsed.fileId());
        }

        List<LogicalDisc> changed = new ArrayList<>();
        LogicalDisc open = strategy != null
                ? logicalDiscRepository.findOpenForUpdate(strategy.getStrategyId()).orElse(null)
                : logicalDiscRepository.findOpenForUpdate().orElse(null);
        LogicalDiscAllocation allocation = null;
        if (open != null) {
            allocation = allocationService.allocate(open.getUsedBytes(),
                    newBlocks(open.getLogicalDiscId(), fileId, parsed.blocks()));
            if (!open.canAccept(allocation.occupiedBytes())) {
                open.seal();
                logicalDiscRepository.save(open);
                changed.add(open);
                open = null;
                allocation = null;
            }
        }
        if (open == null) {
            open = strategy != null
                    ? LogicalDisc.openWithStrategy(nextLogicalDiscId(), strategy)
                    : LogicalDisc.open(nextLogicalDiscId(), capacityBytes);
            allocation = allocationService.allocate(0L,
                    newBlocks(open.getLogicalDiscId(), fileId, parsed.blocks()));
        }
        if (allocation == null) {
            throw new LogicalDiscValidationException("文件块分配失败: " + parsed.fileId());
        }
        if (allocation.occupiedBytes() > capacityBytes) {
            throw new LogicalDiscValidationException("文件块对齐后超过逻辑盘容量: " + parsed.fileId());
        }

        open.addFile(parsed.fileSize(), allocation.occupiedBytes());
        File file = File.create(fileId, open.getLogicalDiscId(), parsed.fileSize(), parsed.filePath(),
                open.getFileCount());
        logicalDiscRepository.save(open);
        fileRepository.save(file, allocation.blocks());
        changed.add(open);
        publishAfterCommit(changed);
        log.info("[逻辑盘] 文件已入盘 | fileId={}, logicalDiscId={}, used={}, capacity={}, status={}",
                file.getFileId().value(), open.getLogicalDiscId().value(), open.getUsedBytes(),
                open.getCapacityBytes(), open.getStatus());
    }

    private OperationStrategy resolveStrategy(LogicalDiscFileMessage message) {
        if (!strategyEnabled) {
            return null;
        }
        if (message.strategyId() != null) {
            return strategyRepository.findById(
                            StrategyId.builder().value(message.strategyId()).build())
                    .orElseThrow(() -> new LogicalDiscValidationException(
                            "策略不存在: " + message.strategyId()));
        }
        List<OperationStrategy> strategies = strategyRepository.findAll();
        if (strategies.size() == 1) {
            return strategies.get(0);
        }
        throw new LogicalDiscValidationException("文件未指定策略，且当前策略不唯一");
    }

    private LogicalDiscId nextLogicalDiscId() {
        return LogicalDiscId.builder().value(idGenerator.generateId()).build();
    }

    private List<FileBlock> newBlocks(LogicalDiscId logicalDiscId, FileId fileId, List<ParsedBlock> parsedBlocks) {
        return parsedBlocks.stream()
                .map(block -> new FileBlock(block.blockId(), logicalDiscId, fileId,
                        block.blockSize(), block.blockPath(), null, null))
                .toList();
    }

    private ParsedFile parse(LogicalDiscFileMessage message) {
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

    private ParsedBlock toParsedBlock(LogicalDiscFileChunkMessage chunk) {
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
