package org.dxy.cases.policy;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.alarm.AlarmService;
import org.dxy.cases.handler.DeviceStateCommandHandler;
import org.dxy.cases.listener.EventListener;
import org.dxy.domain.command.disc.MarkDiscAbnormalCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.event.disc.DiscBindingFailedEvent;
import org.dxy.domain.event.drive.DriveReservationFailedEvent;
import org.dxy.domain.event.exec.BurnFailedEvent;
import org.dxy.domain.event.exec.MigrationFailedEvent;
import org.dxy.domain.event.exec.ScanFailedEvent;
import org.dxy.domain.event.robot.DiscDropAbnormalEvent;
import org.dxy.domain.event.robot.DiscMoveFailedEvent;
import org.dxy.domain.event.robot.ReturnFailedEvent;
import org.dxy.domain.event.task.TaskCancelledEvent;
import org.dxy.domain.event.task.TaskCompletedEvent;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.aggregate.spec.DiscDriveSpec;
import org.dxy.domain.model.aggregate.spec.EjectTraySpec;
import org.dxy.domain.model.aggregate.spec.MoveSpec;
import org.dxy.domain.model.aggregate.spec.MoveTarget;
import org.dxy.domain.model.aggregate.spec.PlaceDiscSpec;
import org.dxy.domain.model.aggregate.spec.RetractTraySpec;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.domain.model.vo.TaskStatus;
import org.springframework.core.annotation.Order;
import org.dxy.cases.support.TaskDeviceResolver;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;


/**
 * 任务终态收敛：失败/取消/完成/人工时标记任务并释放资源。
 * <p>不再执行逆序补偿；光驱有盘时保留 currentDiscId 并标记异常，等待人工处理。</p>
 */
@Slf4j
@Component
@Transactional
// 必须先于 TaskScheduler 执行：完成/取消事件先释放设备锁与资源，再让调度器取下一个任务
@Order(0)
@RequiredArgsConstructor
public class TaskTerminationPolicy implements EventListener<BurnFailedEvent> {
    private final TaskDeviceResolver deviceResolver;


    private final TaskRepository taskRepository;
    private final DriveRepository driveRepository;
    private final DiscRepository discRepository;
    private final AlarmService alarmService;
    private final DeviceStateCommandHandler commandHandler;
    private final EventBus eventBus;

    @Subscribe
    @Override
    public void on(BurnFailedEvent event) {
        onFailure(event.taskId(), null, event.errorCode(), event.reason());
    }

    @Subscribe
    public void on(ScanFailedEvent event) {
        onFailure(event.taskId(), null, event.errorCode(), event.reason());
    }

    @Subscribe
    public void on(MigrationFailedEvent event) {
        onFailure(event.taskId(), null, event.errorCode(), event.reason());
    }

    @Subscribe
    public void on(ReturnFailedEvent event) {
        onFailure(event.taskId(), null, event.errorCode(), event.reason());
    }

    @Subscribe
    public void on(DiscMoveFailedEvent event) {
        onFailure(event.taskId(), null, event.errorCode(), event.reason());
    }

    @Subscribe
    public void on(DiscBindingFailedEvent event) {
        onFailure(event.taskId(), null, event.errorCode(), event.reason());
    }

    @Subscribe
    public void on(DriveReservationFailedEvent event) {
        onFailure(event.taskId(), event.driveId(), event.errorCode(), event.reason());
    }

    @Subscribe
    public void on(DiscDropAbnormalEvent event) {
        commandHandler.handle(MarkDiscAbnormalCommand.builder()
                .discId(event.discId()).taskId(event.taskId())
                .reason("掉盘/卡盘: " + event.abnormalPosition()).build());
        onFailure(event.taskId(), null, "DISC_DROP_ABNORMAL",
                "掉盘/卡盘异常暂态，等待人工处理: " + event.abnormalPosition());
    }

    @Subscribe
    public void on(TaskCompletedEvent event) {
        onCompleted(event.taskId());
    }

    @Subscribe
    public void on(TaskCancelledEvent event) {
        Task task = taskRepository.getById(event.taskId());
        if (task != null && driveIdOf(task) != null) {
            safeReleaseDrive(driveIdOf(task), event.taskId());
        }
    }

    public void onFailure(TaskId taskId, DriveId driveId, String errorCode, String reason) {
        terminate(taskId, driveId, errorCode, reason, true);
    }

    public void onManualRequired(TaskId taskId, DriveId driveId, String reason) {
        terminate(taskId, driveId, "MANUAL_REQUIRED", reason, false);
    }

    public void onCancelled(TaskId taskId, DriveId driveId, String reason) {
        Task task = taskRepository.getById(taskId);
        DriveId targetDrive = driveId != null ? driveId : task != null ? driveIdOf(task) : null;
        if (targetDrive != null) {
            safeReleaseDrive(targetDrive, taskId);
        }
        log.info("[Termination] cancelled | taskId={}, reason={}", taskId.value(), reason);
    }

    public void onCompleted(TaskId taskId) {
    }

    private void terminate(TaskId taskId, DriveId driveId, String errorCode, String reason, boolean alarm) {
        Task task = taskRepository.getById(taskId);
        boolean newlyFailed = task != null && !task.isTerminal();

        DriveId targetDrive = driveId != null ? driveId : task != null ? driveIdOf(task) : null;
        if (targetDrive != null) {
            safeReleaseDrive(targetDrive, taskId);
        }

        if (newlyFailed) {
            task.fail(errorCode, reason);
            taskRepository.update(task);
            flush(task);
        }

        if (alarm && newlyFailed) {
            alarmService.raiseAlarm("TASK_FAILED", taskId, deviceResolver.resolve(task), errorCode + ": " + reason);
        }
    }

    private DriveId driveIdOf(Task task) {
        if (task.getSpec() instanceof MoveSpec spec
                && spec.target() instanceof MoveTarget.ToDrive toDrive) {
            return toDrive.driveId();
        }
        if (task.getSpec() instanceof DiscDriveSpec spec) {
            return spec.driveId();
        }
        if (task.getSpec() instanceof PlaceDiscSpec spec) {
            return spec.driveId();
        }
        if (task.getSpec() instanceof EjectTraySpec spec) {
            return spec.driveId();
        }
        if (task.getSpec() instanceof RetractTraySpec spec) {
            return spec.driveId();
        }
        return null;
    }

    private void safeReleaseDrive(DriveId driveId, TaskId taskId) {
        Drive drive = driveRepository.getById(driveId);
        if (drive == null) {
            return;
        }
        org.dxy.domain.model.aggregate.Disc disc = discRepository.findByCurrentDrive(driveId);
        if (disc == null) {
            drive.forceRelease(taskId);
            driveRepository.save(drive);
            flush(drive);
        } else {
            commandHandler.handle(MarkDiscAbnormalCommand.builder()
                    .discId(disc.getDiscId()).taskId(taskId)
                    .reason("终态收敛: 光驱内仍有盘").build());
            log.warn("[Termination] drive still holds disc | driveId={}, discId={}",
                    driveId.value(), disc.getDiscId().value());
        }
    }

    private void flush(org.dxy.domain.model.aggregate.Aggregate aggregate) {
        for (DomainEvent event : aggregate.pullEvents()) {
            eventBus.post(event);
        }
    }
}
