package org.dxy.cases.logicaldisc;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.listener.EventListener;
import org.dxy.cases.port.in.command.CreateTaskUseCase;
import org.dxy.domain.command.task.CreateTaskCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.event.logicaldisc.LogicalDiscSealedEvent;
import org.dxy.domain.event.task.TaskCancelledEvent;
import org.dxy.domain.event.task.TaskCompletedEvent;
import org.dxy.domain.event.task.TaskFailedEvent;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.DiscSide;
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
import org.dxy.domain.port.repository.DiscSideRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.service.DiscSideTarget;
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
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 逻辑盘刻录编排：封盘后选盘/选光驱，创建 BURN 任务，并在任务成功后把逻辑盘收敛为 COMPLETED。
 * <p>逻辑盘在刻录期间保持 SEALED，不感知任务进度；任务失败后仍保持 SEALED，可换盘重试。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LogicalDiscBurnCoordinator implements EventListener<LogicalDiscSealedEvent> {

    private final LogicalDiscRepository logicalDiscRepository;
    private final DiscRepository discRepository;
    private final DiscSideRepository discSideRepository;
    private final DriveRepository driveRepository;
    private final OperationStrategyRepository strategyRepository;
    private final TaskRepository taskRepository;
    private final CreateTaskUseCase createTaskUseCase;
    private final PlatformTransactionManager transactionManager;
    private final EventBus eventBus;

    @Override
    @Subscribe
    public void on(LogicalDiscSealedEvent event) {
        LogicalDisc disc = logicalDiscRepository.getById(event.logicalDiscId());
        if (disc == null) {
            return;
        }
        BurnMode mode = burnModeOf(disc);
        if (mode == BurnMode.MANUAL || mode == BurnMode.SCHEDULED) {
            return;
        }
        processSealed(event.logicalDiscId());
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

    /** 兜底巡检：处理所有 SEALED 逻辑盘，包含因下一完整块放不下而留有尾部空间的盘。 */
    @Scheduled(fixedDelayString = "${device-job.logical-disc.sweep-interval-ms:30000}")
    public void sweep() {
        for (LogicalDisc disc : logicalDiscRepository.listByStatus(LogicalDiscStatus.SEALED)) {
            BurnMode mode = burnModeOf(disc);
            if (mode == BurnMode.MANUAL || mode == BurnMode.SCHEDULED) {
                continue;
            }
            try {
                processSealed(disc.getLogicalDiscId());
            } catch (RuntimeException ex) {
                log.error("[逻辑盘] 巡检选盘失败 | logicalDiscId={}", disc.getLogicalDiscId().value(), ex);
            }
        }
    }

    public void processSealed(LogicalDiscId logicalDiscId) {
        transactionTemplate().executeWithoutResult(status -> {
            LogicalDisc disc = logicalDiscRepository.getById(logicalDiscId);
            if (disc == null || disc.getStatus() != LogicalDiscStatus.SEALED) {
                return;
            }
            if (burnModeOf(disc) == BurnMode.MANUAL) {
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
                    .build());
            Task task = taskRepository.getById(TaskId.builder().value(result.taskId()).build());
            if (task == null) {
                throw new IllegalStateException("BURN 任务创建后读取失败: " + result.taskId());
            }
            syncFromTask(disc, task);
        });
    }

    private void reconcileTask(TaskId taskId) {
        transactionTemplate().executeWithoutResult(status -> {
            Task task = taskRepository.getById(taskId);
            if (task == null || task.getTaskType() != TaskType.BURN) {
                return;
            }
            if (!(task.getSpec() instanceof BurnSpec burnSpec) || burnSpec.logicalDiscId() == null) {
                return;
            }
            LogicalDisc disc = logicalDiscRepository.getById(burnSpec.logicalDiscId());
            if (disc == null || disc.getStatus() == LogicalDiscStatus.COMPLETED) {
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
        boolean bound = bindIfNecessary(disc, spec.discId());
        if (task.getStatus() == TaskStatus.SUCCESS) {
            recordPhysicalDiscUsage(spec, disc);
            disc.markCompleted();
            saveAndPublish(disc);
            return;
        }
        // PENDING / RUNNING / FAILED / CANCELLED：逻辑盘保持 SEALED，只记录本次使用的物理光盘
        if (bound) {
            saveAndPublish(disc);
        }
    }

    private boolean bindIfNecessary(LogicalDisc disc, DiscId discId) {
        if (discId == null || discId.equals(disc.getDiscId())) {
            return false;
        }
        disc.bindDisc(discId);
        return true;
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
        return strategyRepository.getById(logicalDisc.getStrategyId());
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
        Set<Long> boundDiscIds = logicalDiscRepository.listBoundDiscIds();
        OperationStrategy strategy = strategyOf(logicalDisc);
        List<Disc> available = strategy != null
                ? discRepository.listAvailableForStrategy(strategy.getDeviceId(),
                        List.copyOf(strategy.getMagazineIds()), strategy.getDiscModel())
                : discRepository.listAvailable();
        List<Disc> discs = available.stream()
                .filter(disc -> disc.getDeviceId() != null)
                .filter(disc -> !boundDiscIds.contains(disc.getDiscId().value()))
                .sorted(Comparator.comparing(disc -> disc.getDiscId().value()))
                .toList();
        Map<String, DiscSide> sideByDiscAndType = discSideRepository
                .listByDiscIds(discs.stream().map(Disc::getDiscId).toList())
                .stream()
                .collect(Collectors.toMap(
                        side -> sideKey(side.getDiscId(), side.getSide().name()),
                        side -> side,
                        (first, second) -> first));
        List<Drive> drives = driveRepository.listIdle().stream()
                .filter(drive -> drive.getDeviceId() != null)
                .sorted(Comparator.comparing(drive -> drive.getDriveId().value()))
                .toList();
        for (Disc disc : discs) {
            DiscSide side = sideByDiscAndType.get(sideKey(disc.getDiscId(), disc.getFaceUpSide().name()));
            DiscSideTarget target = side != null ? new DiscSideTarget(disc, side) : null;
            if (!canUse(target, logicalDisc.getUsedBytes())) {
                continue;
            }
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
        DiscSide side = discSideRepository.findByDiscIdAndSide(physical.getDiscId(), physical.getFaceUpSide());
        if (side == null) {
            log.warn("[逻辑盘] 光盘盘面不存在，跳过容量回写 | discId={}, side={}",
                    spec.discId().value(), physical.getFaceUpSide());
            return;
        }
        side.addUsedCapacity(logicalDisc.getUsedBytes());
        side.close();
        discSideRepository.save(side);
    }

    private String sideKey(org.dxy.domain.model.vo.id.DiscId discId, String side) {
        return discId.value() + ":" + side;
    }

    /**
     * 当前朝上盘面是否可用于本次逻辑盘写入。
     */
    static boolean canUse(Disc disc, DiscSide side, long requiredBytes) {
        return disc != null
                && side != null
                && side.getDiscId().equals(disc.getDiscId())
                && side.getSide() == disc.getFaceUpSide()
                && side.isWritable()
                && side.remainingCapacity() >= requiredBytes;
    }

    static boolean canUse(DiscSideTarget target, long requiredBytes) {
        return target != null && canUse(target.disc(), target.discSide(), requiredBytes);
    }

    private TransactionTemplate transactionTemplate() {
        return new TransactionTemplate(transactionManager);
    }

    private record ResourcePair(DiscId discId, DriveId driveId) {
    }
}
