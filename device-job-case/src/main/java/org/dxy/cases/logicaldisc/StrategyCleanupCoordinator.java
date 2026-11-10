package org.dxy.cases.logicaldisc;

import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.listener.EventListener;
import org.dxy.domain.event.file.LogicalDiscArchivedEvent;
import org.dxy.domain.model.aggregate.File;
import org.dxy.domain.model.aggregate.LogicalDisc;
import org.dxy.domain.model.aggregate.OperationStrategy;
import org.dxy.domain.model.vo.CleanMode;
import org.dxy.domain.model.vo.DeviceResult;
import org.dxy.domain.model.vo.FileCleanupRequest;
import org.dxy.domain.model.vo.LogicalDiscStatus;
import org.dxy.domain.model.vo.id.FileId;
import org.dxy.domain.port.FileCleanupPort;
import org.dxy.domain.port.repository.FileRepository;
import org.dxy.domain.port.repository.LogicalDiscRepository;
import org.dxy.domain.port.repository.OperationStrategyRepository;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 策略驱动的文件清理：刻录后清理与定时清理。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StrategyCleanupCoordinator implements EventListener<LogicalDiscArchivedEvent> {

    private final LogicalDiscRepository logicalDiscRepository;
    private final OperationStrategyRepository strategyRepository;
    private final FileRepository fileRepository;
    private final FileCleanupPort fileCleanupPort;

    @Override
    @Subscribe
    public void on(LogicalDiscArchivedEvent event) {
        LogicalDisc disc = logicalDiscRepository.findById(event.logicalDiscId()).orElse(null);
        OperationStrategy strategy = strategyOf(disc);
        if (strategy == null || strategy.getCleanPolicy().mode() != CleanMode.AFTER_BURN) {
            return;
        }
        clean(disc);
    }

    /** 定时清理：处理指定策略下已刻录逻辑盘的在线文件。 */
    public void cleanForStrategy(OperationStrategy strategy) {
        if (!strategy.getCleanPolicy().isScheduled()) {
            return;
        }
        for (LogicalDisc disc : logicalDiscRepository.findByStrategyIdAndStatus(
                strategy.getStrategyId(), LogicalDiscStatus.COMPLETED)) {
            clean(disc);
        }
    }

    /** 逻辑盘当前策略；历史逻辑盘可能没有策略。 */
    private OperationStrategy strategyOf(LogicalDisc disc) {
        if (disc == null || !disc.hasStrategy()) {
            return null;
        }
        return strategyRepository.findById(disc.getStrategyId()).orElse(null);
    }

    private void clean(LogicalDisc disc) {
        List<FileId> cleanable = fileRepository.findByLogicalDiscId(disc.getLogicalDiscId()).stream()
                .filter(file -> file.isArchived() && file.isOnline() && !file.isCleanupRequested())
                .sorted(Comparator.comparing(file -> file.getFileId().value()))
                .map(File::getFileId)
                .toList();
        if (cleanable.isEmpty()) {
            return;
        }
        String batchKey = cleanable.stream()
                .map(fileId -> String.valueOf(fileId.value()))
                .collect(Collectors.joining(","));
        String requestId = "strategy-clean:" + disc.getLogicalDiscId().value()
                + ":" + Integer.toHexString(batchKey.hashCode());
        DeviceResult result = fileCleanupPort.requestCleanup(new FileCleanupRequest(
                disc.getStrategyId(), disc.getLogicalDiscId(), cleanable, requestId));
        if (result == null || !result.isSuccess()) {
            log.warn("[文件清理] 请求失败，保持可重试 | logicalDiscId={}, requestId={}, reason={}",
                    disc.getLogicalDiscId().value(), requestId,
                    result != null ? result.getMessage() : "cleanup port returned null");
            return;
        }
        for (FileId fileId : cleanable) {
            File file = fileRepository.findById(fileId).orElse(null);
            if (file != null) {
                file.markCleanupRequested();
                fileRepository.save(file);
            }
        }
        log.info("[文件清理] 请求已提交 | logicalDiscId={}, files={}, requestId={}",
                disc.getLogicalDiscId().value(), cleanable.size(), requestId);
    }
}
