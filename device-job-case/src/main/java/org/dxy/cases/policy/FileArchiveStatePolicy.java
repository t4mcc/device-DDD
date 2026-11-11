package org.dxy.cases.policy;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.listener.EventListener;
import org.dxy.domain.event.file.LogicalDiscArchivedEvent;
import org.dxy.domain.event.task.TaskCompletedEvent;
import org.dxy.domain.model.aggregate.File;
import org.dxy.domain.model.aggregate.LogicalDisc;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.aggregate.spec.BurnSpec;
import org.dxy.domain.model.aggregate.spec.CleanSpec;
import org.dxy.domain.model.aggregate.spec.MigrateSpec;
import org.dxy.domain.model.entity.FileBlock;
import org.dxy.domain.model.vo.LogicalDiscStatus;
import org.dxy.domain.model.vo.id.FileId;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.port.repository.FileRepository;
import org.dxy.domain.port.repository.LogicalDiscRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;

/**
 * 文件归档状态策略：任务成功后把文件收敛到最终 online/archived 状态。
 */
@Slf4j
@Component
@Transactional
@RequiredArgsConstructor
public class FileArchiveStatePolicy implements EventListener<TaskCompletedEvent> {

    private final TaskRepository taskRepository;
    private final FileRepository fileRepository;
    private final LogicalDiscRepository logicalDiscRepository;
    private final EventBus eventBus;

    @Override
    @Subscribe
    public void on(TaskCompletedEvent event) {
        Task task = taskRepository.getById(event.taskId()).orElse(null);
        if (task == null) {
            return;
        }
        if (task.getSpec() instanceof BurnSpec burnSpec && burnSpec.logicalDiscId() != null) {
            boolean archivedAny = false;
            for (File file : fileRepository.findByLogicalDiscId(burnSpec.logicalDiscId())) {
                if (allBlocksBurned(file, burnSpec.logicalDiscId())) {
                    file.markArchived();
                    fileRepository.save(file);
                    archivedAny = true;
                }
            }
            if (archivedAny) {
                publishAfterCommit(burnSpec.logicalDiscId());
            }
            return;
        }
        if (task.getSpec() instanceof MigrateSpec migrateSpec && migrateSpec.logicalDiscId() != null) {
            for (File file : fileRepository.findByLogicalDiscId(migrateSpec.logicalDiscId())) {
                file.markOnlineRestored();
                fileRepository.save(file);
            }
            return;
        }
        if (task.getSpec() instanceof CleanSpec cleanSpec) {
            for (FileId fileId : cleanSpec.fileIds()) {
                File file = fileRepository.findById(fileId).orElse(null);
                if (file != null) {
                    file.markOnlineRemoved();
                    fileRepository.save(file);
                }
            }
        }
    }

    /**
     * 文件可能跨多个逻辑盘：只有所有块所在逻辑盘都已刻录完成，才能归档。
     * <p>当前 BURN 成功的盘视为已完成，避免事件监听顺序导致状态尚未回写。</p>
     */
    private boolean allBlocksBurned(File file, LogicalDiscId burnedDiscId) {
        List<LogicalDiscId> discIds = fileRepository.findBlocksByFileId(file.getFileId()).stream()
                .map(FileBlock::getLogicalDiscId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .toList();
        if (discIds.isEmpty()) {
            return false;
        }
        for (LogicalDiscId discId : discIds) {
            if (discId.equals(burnedDiscId)) {
                continue;
            }
            LogicalDisc disc = logicalDiscRepository.findById(discId).orElse(null);
            if (disc == null || disc.getStatus() != LogicalDiscStatus.COMPLETED) {
                return false;
            }
        }
        return true;
    }

    private void publishAfterCommit(LogicalDiscId logicalDiscId) {
        LogicalDiscArchivedEvent event = LogicalDiscArchivedEvent.builder()
                .logicalDiscId(logicalDiscId)
                .build();
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    eventBus.post(event);
                }
            });
        } else {
            eventBus.post(event);
        }
    }
}
