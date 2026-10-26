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
import org.dxy.domain.event.device.DeviceLockRejectedEvent;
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
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.aggregate.spec.DiscDriveSpec;
import org.dxy.domain.model.aggregate.spec.EjectTraySpec;
import org.dxy.domain.model.aggregate.spec.PlaceDiscSpec;
import org.dxy.domain.model.aggregate.spec.RetractTraySpec;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.type.constant.TaskStatus;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * 任务终态收敛：失败/取消/完成/人工时标记任务并释放资源。
 * <p>不再执行逆序补偿；光驱有盘时保留 currentDiscId 并标记异常，等待人工处理。</p>
 */
@Slf4j
@Component
// 必须先于 TaskScheduler 执行：完成/取消事件先释放设备锁与资源，再让调度器取下一个任务
@Order(0)
@RequiredArgsConstructor
public class TaskTerminationPolicy implements EventListener<BurnFailedEvent> {

    private static final DeviceId DEMO_DEVICE = DeviceId.builder().value(1L).build();

    private final TaskRepository taskRepository;
    private final DriveRepository driveRepository;
    private final DeviceRepository deviceRepository;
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
    public void on(DeviceLockRejectedEvent event) {
        onFailure(event.taskId(), null, "DEVICE_LOCK_REJECTED",
                "设备执行权被占用，当前持有者: " + (event.currentOwner() != null ? event.currentOwner().value() : null));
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
        Task task = taskRepository.getById(event.taskId()).orElse(null);
        if (task != null && driveIdOf(task) != null) {
            safeReleaseDrive(driveIdOf(task), event.taskId());
        }
        releaseLock(event.taskId());
    }

    public void onFailure(TaskId taskId, DriveId driveId, String errorCode, String reason) {
        terminate(taskId, driveId, errorCode, reason, true);
    }

    public void onManualRequired(TaskId taskId, DriveId driveId, String reason) {
        terminate(taskId, driveId, "MANUAL_REQUIRED", reason, false);
    }

    public void onCancelled(TaskId taskId, DriveId driveId, String reason) {
        Optional<Task> taskOpt = taskRepository.getById(taskId);
        DriveId targetDrive = driveId != null ? driveId : taskOpt.map(this::driveIdOf).orElse(null);
        if (targetDrive != null) {
            safeReleaseDrive(targetDrive, taskId);
        }
        releaseLock(taskId);
        log.info("[Termination] cancelled | taskId={}, reason={}", taskId.value(), reason);
    }

    public void onCompleted(TaskId taskId) {
        releaseLock(taskId);
    }

    private void terminate(TaskId taskId, DriveId driveId, String errorCode, String reason, boolean alarm) {
        Optional<Task> taskOpt = taskRepository.getById(taskId);
        boolean newlyFailed = taskOpt
                .map(task -> task.getStatus() != TaskStatus.FAILED
                        && task.getStatus() != TaskStatus.CANCELLED
                        && task.getStatus() != TaskStatus.SUCCESS)
                .orElse(false);

        DriveId targetDrive = driveId != null ? driveId : taskOpt.map(this::driveIdOf).orElse(null);
        if (targetDrive != null) {
            safeReleaseDrive(targetDrive, taskId);
        }

        if (newlyFailed) {
            Task task = taskOpt.orElseThrow();
            task.fail(errorCode, reason);
            taskRepository.update(task);
            flush(task);
        }
        releaseLock(taskId);

        if (alarm && newlyFailed) {
            alarmService.raiseAlarm("TASK_FAILED", taskId, DEMO_DEVICE.value(), errorCode + ": " + reason);
        }
    }

    private DriveId driveIdOf(Task task) {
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
        if (drive.getCurrentDiscId() == null) {
            drive.forceRelease(taskId);
            driveRepository.save(drive);
            flush(drive);
        } else {
            commandHandler.handle(MarkDiscAbnormalCommand.builder()
                    .discId(drive.getCurrentDiscId()).taskId(taskId)
                    .reason("终态收敛: 光驱内仍有盘").build());
            log.warn("[Termination] drive still holds disc, keep currentDiscId | driveId={}, discId={}",
                    driveId.value(), drive.getCurrentDiscId().value());
        }
    }

    private void releaseLock(TaskId taskId) {
        Device device = deviceRepository.load(DEMO_DEVICE);
        if (device != null) {
            device.releaseLock(taskId);
            deviceRepository.save(device);
            flush(device);
        }
    }

    private void flush(org.dxy.domain.model.aggregate.Aggregate aggregate) {
        for (DomainEvent event : aggregate.pullEvents()) {
            eventBus.post(event);
        }
    }
}
