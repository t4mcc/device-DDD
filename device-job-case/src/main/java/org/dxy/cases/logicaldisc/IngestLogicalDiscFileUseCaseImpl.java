package org.dxy.cases.logicaldisc;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.LogicalDisc;
import org.dxy.domain.model.aggregate.LogicalDiscFile;
import org.dxy.domain.model.vo.LogicalDiscChunk;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.domain.port.repository.LogicalDiscRepository;
import org.dxy.type.dto.logicaldisc.LogicalDiscFileChunkMessage;
import org.dxy.type.dto.logicaldisc.LogicalDiscFileMessage;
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
    private final LogicalDiscCapacityPolicy capacityPolicy;
    private final IdGenerator idGenerator;
    private final EventBus eventBus;

    @Override
    @Transactional
    public void ingest(LogicalDiscFileMessage message) {
        ParsedFile parsed = parse(message);
        log.info("[逻辑盘] 收到文件 | fileId={}, size={}, chunks={}",
                parsed.fileId(), parsed.fileSize(), parsed.chunks().size());

        LogicalDiscFile existingFile = logicalDiscRepository.findFileByFileId(parsed.fileId()).orElse(null);
        if (existingFile != null) {
            if (existingFile.sameContent(parsed.fileId(), parsed.fileSize(), parsed.filePath(), parsed.chunks())) {
                log.info("[逻辑盘] 幂等命中 | fileId={}", parsed.fileId());
                return;
            }
            throw new LogicalDiscValidationException("同一文件ID收到不同内容: " + parsed.fileId());
        }

        long capacityBytes = capacityPolicy.capacityBytes();
        if (parsed.fileSize() > capacityBytes) {
            throw new LogicalDiscValidationException("文件超过逻辑盘容量: " + parsed.fileId());
        }

        List<LogicalDisc> changed = new ArrayList<>();
        LogicalDisc open = logicalDiscRepository.findOpenForUpdate().orElse(null);
        if (open != null && !open.canAccept(parsed.fileSize())) {
            open.seal();
            logicalDiscRepository.save(open);
            changed.add(open);
            open = null;
        }
        if (open == null) {
            open = LogicalDisc.open(nextLogicalDiscId(), capacityBytes);
        }
        LogicalDiscFile file = new LogicalDiscFile(open.getLogicalDiscId(), parsed.fileId(),
                parsed.fileSize(), parsed.filePath(), parsed.chunks());
        open.addFile(file.fileSize());
        logicalDiscRepository.save(open);
        logicalDiscRepository.saveFile(file, open.getFileCount());
        changed.add(open);
        publishAfterCommit(changed);
        log.info("[逻辑盘] 文件已入盘 | fileId={}, logicalDiscId={}, used={}, capacity={}, status={}",
                file.fileId(), open.getLogicalDiscId().value(), open.getUsedBytes(),
                open.getCapacityBytes(), open.getStatus());
    }

    private LogicalDiscId nextLogicalDiscId() {
        return LogicalDiscId.builder().value(idGenerator.generateId()).build();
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
            List<LogicalDiscChunk> chunks = message.chunks().stream()
                    .map(this::toDomainChunk)
                    .toList();
            Set<Long> chunkIds = new HashSet<>();
            long total = 0L;
            for (LogicalDiscChunk chunk : chunks) {
                if (!chunkIds.add(chunk.chunkId())) {
                    throw new IllegalArgumentException("文件块ID重复: " + chunk.chunkId());
                }
                try {
                    total = Math.addExact(total, chunk.chunkSize());
                } catch (ArithmeticException ex) {
                    throw new IllegalArgumentException("文件块大小总和溢出: " + message.fileId(), ex);
                }
            }
            if (total != message.fileSize()) {
                throw new IllegalArgumentException("文件块大小之和与文件大小不一致: " + message.fileId());
            }
            return new ParsedFile(message.fileId(), message.fileSize(), message.filePath(), chunks);
        } catch (IllegalArgumentException ex) {
            throw new LogicalDiscValidationException(ex.getMessage(), ex);
        }
    }

    private LogicalDiscChunk toDomainChunk(LogicalDiscFileChunkMessage chunk) {
        if (chunk == null) {
            throw new IllegalArgumentException("文件块不能为空");
        }
        return new LogicalDiscChunk(chunk.chunkId(), chunk.chunkSize(), chunk.chunkPath());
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

    private record ParsedFile(Long fileId, long fileSize, String filePath, List<LogicalDiscChunk> chunks) {
    }
}
