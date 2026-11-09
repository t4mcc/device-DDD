package org.dxy.cases.logicaldisc;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.listener.EventListener;
import org.dxy.cases.port.in.command.CreateTaskUseCase;
import org.dxy.domain.command.task.CreateTaskCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.event.logicaldisc.LogicalDiscFullEvent;
import org.dxy.domain.event.task.TaskCancelledEvent;
import org.dxy.domain.event.task.TaskCompletedEvent;
import org.dxy.domain.event.task.TaskFailedEvent;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.LogicalDisc;
import org.dxy.domain.model.aggregate.OperationStrategy;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.aggregate.spec.BurnSpec;
import org.dxy.domain.model.vo.BurnMode;
import org.dxy.domain.model.vo.LogicalDiscStatus;
import org.dxy.domain.model.vo.TaskStatus;
import org.dxy.domain.model.vo.TaskType;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.LogicalDiscRepository;
import org.dxy.domain.port.repository.OperationStrategyRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.type.dto.device.TaskResult;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * 逻辑盘刻录编排：封盘后选盘/选光驱，创建 BURN 任务，并回写任务终态。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LogicalDiscBurnCoordinator implements EventListener<LogicalDiscFullEvent> {

    private final LogicalDiscRepository logicalDiscRepository;
    private final DiscRepository discRepository;
    private final DriveRepository driveRepository;
    private final OperationStrategyRepository strategyRepository;
    private final TaskRepository taskRepository;
    private final CreateTaskUseCase createTaskUseCase;
    private final PlatformTransactionManager transactionManager;
    private final EventBus eventBus;

    @Override
    @Subscribe
    public void on(LogicalDiscFullEvent event) {
        LogicalDisc disc = logicalDiscRepository.findById(event.logicalDiscId()).orElse(null);
        if (disc == null) {
            return;
        }
        BurnMode mode = burnModeOf(disc);
        if (mode == BurnMode.MANUAL || mode == BurnMode.SCHEDULED) {
            return;
        }
        processFull(event.logicalDiscId());
    }

    @Subscribe
    public void on(TaskCompletedEvent event) {
        reconcileTask(event.taskId());
    }

    @Subscribe
    public void on(TaskFailedEvent event) {
        reconcileTask(event.taskId());
    }

    @Subscribe
    public void on(TaskCancelledEvent event) {
        reconcileTask(event.taskId());
    }

    /**
     * 兜底巡检：处理 FULL 未创建任务、BURNING 但任务已终态的逻辑盘。
     */
    @Scheduled(fixedDelayString = "${device-job.logical-disc.sweep-interval-ms:30000}")
    public void sweep() {
        for (LogicalDisc disc : logicalDiscRepository.findByStatus(LogicalDiscStatus.FULL)) {
            BurnMode mode = burnModeOf(disc);
            if (mode == BurnMode.MANUAL || mode == BurnMode.SCHEDULED) {
                continue;
            }
            try {
                processFull(disc.getLogicalDiscId());
            } catch (RuntimeException ex) {
                log.error("[逻辑盘] 巡检选盘失败 | logicalDiscId={}", disc.getLogicalDiscId().value(), ex);
            }
        }
        for (LogicalDisc disc : logicalDiscRepository.findByStatus(LogicalDiscStatus.BURNING)) {
            if (disc.getBurnTaskId() != null) {
                try {
                    reconcileTask(disc.getBurnTaskId());
                } catch (RuntimeException ex) {
                    log.error("[逻辑盘] 巡检状态回写失败 | logicalDiscId={}", disc.getLogicalDiscId().value(), ex);
                }
            }
        }
    }

    public void processFull(LogicalDiscId logicalDiscId) {
        transactionTemplate().executeWithoutResult(status -> {
            LogicalDisc disc = logicalDiscRepository.findByIdForUpdate(logicalDiscId).orElse(null);
            if (disc == null || disc.getStatus() != LogicalDiscStatus.FULL) {
                return;
            }
            if (burnModeOf(disc) == BurnMode.MANUAL) {
                return;
            }

            Optional<Task> existingTask = taskRepository.findByRequestId(requestId(disc));
            if (existingTask.isPresent()) {
                syncFromTask(disc, existingTask.get());
                return;
            }
            if (disc.getBurnTaskId() != null) {
                taskRepository.getById(disc.getBurnTaskId()).ifPresent(task -> syncFromTask(disc, task));
                return;
            }

            ResourcePair pair = selectPair(disc);
            if (pair == null) {
                log.info("[逻辑盘] 暂无可用光盘/光驱 | logicalDiscId={}", logicalDiscId.value());
                return;
            }

            TaskResult result = createTaskUseCase.create(CreateTaskCommand.builder()
                    .taskType(TaskType.BURN)
                    .discId(pair.discId())
                    .driveId(pair.driveId())
                    .logicalDiscId(logicalDiscId)
                    .requestId(requestId(disc))
                    .build());
            Task task = taskRepository.getById(TaskId.builder().value(result.taskId()).build()).orElse(null);
            if (task == null) {
                throw new IllegalStateException("BURN 任务创建后读取失败: " + result.taskId());
            }
            syncFromTask(disc, task);
        });
    }

    private void reconcileTask(TaskId taskId) {
        transactionTemplate().executeWithoutResult(status -> {
            Task task = taskRepository.getById(taskId).orElse(null);
            if (task == null || task.getTaskType() != TaskType.BURN) {
                return;
            }
            if (!(task.getSpec() instanceof BurnSpec burnSpec) || burnSpec.logicalDiscId() == null) {
                return;
            }
            LogicalDisc disc = logicalDiscRepository.findByIdForUpdate(burnSpec.logicalDiscId()).orElse(null);
            if (disc == null || disc.getStatus() == LogicalDiscStatus.BURNED
                    || disc.getStatus() == LogicalDiscStatus.BURN_FAILED) {
                return;
            }
            syncFromTask(disc, task);
        });
    }

    private void syncFromTask(LogicalDisc disc, Task task) {
        if (!(task.getSpec() instanceof BurnSpec spec) || spec.logicalDiscId() == null
                || !spec.logicalDiscId().equals(disc.getLogicalDiscId())) {
            return;
        }
        if (task.getStatus() == TaskStatus.SUCCESS) {
            ensureBurning(disc, spec, task.getTaskId());
            recordPhysicalDiscUsage(spec, disc);
            disc.markBurned();
            saveAndPublish(disc);
            return;
        }
        if (task.getStatus() == TaskStatus.FAILED || task.getStatus() == TaskStatus.CANCELLED) {
            ensureBurning(disc, spec, task.getTaskId());
            disc.markBurnFailed(task.getErrorCode() != null ? task.getErrorCode() : "TASK_CANCELLED",
                    task.getErrorReason() != null ? task.getErrorReason() : "任务已取消");
            saveAndPublish(disc);
            return;
        }
        if (disc.getStatus() == LogicalDiscStatus.FULL) {
            disc.markBurning(spec.discId(), task.getTaskId());
            saveAndPublish(disc);
        }
    }

    private void ensureBurning(LogicalDisc disc, BurnSpec spec, TaskId taskId) {
        if (disc.getStatus() == LogicalDiscStatus.FULL) {
            disc.markBurning(spec.discId(), taskId);
        }
    }

    private void saveAndPublish(LogicalDisc disc) {
        logicalDiscRepository.save(disc);
        List<DomainEvent> events = new ArrayList<>(disc.pullEvents());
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

    /** 逻辑盘当前策略；历史逻辑盘可能没有策略。 */
    private OperationStrategy strategyOf(LogicalDisc logicalDisc) {
        if (logicalDisc == null || !logicalDisc.hasStrategy()) {
            return null;
        }
        return strategyRepository.findById(logicalDisc.getStrategyId()).orElse(null);
    }

    /**
     * 有策略时读取策略刻录模式；策略缺失时按 MANUAL 处理，避免误用全局选盘。
     * 没有策略的历史逻辑盘按旧的满盘自动刻录处理。
     */
    private BurnMode burnModeOf(LogicalDisc logicalDisc) {
        if (logicalDisc != null && logicalDisc.hasStrategy()) {
            OperationStrategy strategy = strategyOf(logicalDisc);
            return strategy != null ? strategy.getBurnPolicy().mode() : BurnMode.MANUAL;
        }
        return BurnMode.ON_FULL;
    }

    private ResourcePair selectPair(LogicalDisc logicalDisc) {
        Set<Long> boundDiscIds = logicalDiscRepository.findBoundDiscIds();
        OperationStrategy strategy = strategyOf(logicalDisc);
        List<Disc> available = strategy != null
                ? discRepository.findAvailableForStrategy(strategy.getDeviceId(),
                        List.copyOf(strategy.getMagazineIds()), strategy.getDiscModel())
                : discRepository.findAvailable();
        List<Disc> discs = available.stream()
                .filter(Disc::isAvailableForBurn)
                .filter(disc -> disc.getUsableCapacity() != null
                        && disc.getUsableCapacity() - disc.getUsedCapacity() >= logicalDisc.getUsedBytes())
                .filter(disc -> disc.getDeviceId() != null)
                .filter(disc -> !boundDiscIds.contains(disc.getDiscId().value()))
                .sorted(Comparator.comparing(disc -> disc.getDiscId().value()))
                .toList();
        List<Drive> drives = driveRepository.findIdle().stream()
                .filter(drive -> drive.getDeviceId() != null)
                .sorted(Comparator.comparing(drive -> drive.getDriveId().value()))
                .toList();
        for (Disc disc : discs) {
            for (Drive drive : drives) {
                if (disc.getDeviceId().equals(drive.getDeviceId())) {
                    return new ResourcePair(disc.getDiscId(), drive.getDriveId());
                }
            }
        }
        return null;
    }

    private void recordPhysicalDiscUsage(BurnSpec spec, LogicalDisc logicalDisc) {
        if (logicalDisc.getUsedBytes() <= 0) {
            return;
        }
        Disc physical = discRepository.getById(spec.discId());
        if (physical == null) {
            log.warn("[逻辑盘] 物理光盘不存在，跳过容量回写 | discId={}", spec.discId().value());
            return;
        }
        physical.addUsedCapacity(logicalDisc.getUsedBytes());
        discRepository.save(physical);
    }

    private String requestId(LogicalDisc disc) {
        if (disc.hasStrategy()) {
            return "strategy-burn:" + disc.getLogicalDiscId().value();
        }
        return "logical-disc-burn:" + disc.getLogicalDiscId().value();
    }

    private TransactionTemplate transactionTemplate() {
        return new TransactionTemplate(transactionManager);
    }

    private record ResourcePair(DiscId discId, DriveId driveId) {
    }
}
