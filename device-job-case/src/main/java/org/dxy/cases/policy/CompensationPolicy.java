package org.dxy.cases.policy;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.alarm.AlarmService;
import org.dxy.cases.handler.DeviceStateCommandHandler;
import org.dxy.cases.listener.EventListener;
import org.dxy.cases.process.CompensationAction;
import org.dxy.cases.process.CompensationEntry;
import org.dxy.cases.process.CompensationRegistry;
import org.dxy.cases.process.CompensationResult;
import org.dxy.cases.process.ProcessContext;
import org.dxy.cases.process.ProcessInstance;
import org.dxy.cases.process.ProcessTermination;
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
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * 失败/取消/完成 扫尾（事件驱动，全部经命令落到聚合）。
 * <p>光驱释放按阶段：无盘 → ForceReleaseDrive；有盘 → MarkDiscAbnormal（保留 currentDiscId）。
 * 任何失败/取消/掉盘 → FailTask + ReleaseDeviceLock（执行权释放唯一入口）。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CompensationPolicy implements EventListener<BurnFailedEvent> {

    private static final DeviceId DEMO_DEVICE = DeviceId.builder().value(1L).build();

    private final TaskRepository taskRepository;
    private final DriveRepository driveRepository;
    private final DeviceRepository deviceRepository;
    private final AlarmService alarmService;
    private final DeviceStateCommandHandler commandHandler;
    private final EventBus eventBus;
    private final CompensationRegistry compensationRegistry;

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
                "设备执行权被占用，当前持有者=" + (event.currentOwner() != null ? event.currentOwner().value() : null));
    }

    /** 掉盘/卡盘：光盘进入异常暂态，任务失败并释放执行权，等待操作员 RecoverDisc。 */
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
        releaseLock(event.taskId());
    }

    @Subscribe
    public void on(TaskCancelledEvent event) {
        Task task = taskRepository.getById(event.taskId()).orElse(null);
        if (task != null && task.getDriveId() != null) {
            safeReleaseDrive(task.getDriveId(), event.taskId());
        }
        releaseLock(event.taskId());
    }

    /**
     * 步骤级补偿 + 统一扫尾（Process Manager 的唯一补偿入口）。
     * <p>按补偿日志 LIFO 逆序执行注册的补偿动作；无论补偿是否全部成功，
     * 都会执行任务 FAILED、释放执行权与告警，保证系统不悬挂。</p>
     */
    public CompensationResult compensate(ProcessInstance instance) {
        return compensate(instance, ProcessTermination.FAILURE);
    }

    public CompensationResult compensate(ProcessInstance instance, ProcessTermination termination) {
        if (instance == null || instance.getProcessId() == null) {
            return CompensationResult.ok();
        }
        ProcessContext context = new ProcessContext(instance);
        List<CompensationEntry> entries = new ArrayList<>(instance.getCompensationLog());
        Collections.reverse(entries);
        List<String> failures = new ArrayList<>();
        for (CompensationEntry entry : entries) {
            Optional<CompensationAction> action = compensationRegistry.find(entry.getAction());
            if (action.isEmpty()) {
                log.debug("[Compensation] no action registered | processId={}, action={}",
                        instance.getProcessId(), entry.getAction());
                continue;
            }
            try {
                action.get().compensate(context, entry);
            } catch (Exception ex) {
                log.error("[Compensation] action failed | processId={}, action={}",
                        instance.getProcessId(), entry.getAction(), ex);
                failures.add(entry.getAction() + ": " + ex.getMessage());
            }
        }
        TaskId taskId = TaskId.builder().value(instance.getProcessId()).build();
        if (termination == ProcessTermination.CANCELLATION) {
            onCancelled(taskId, context.driveId(), instance.getLastError());
        } else {
            onFailure(taskId, context.driveId(), "PROCESS_FAILED",
                    instance.getLastError() != null ? instance.getLastError() : "process failed");
        }
        return failures.isEmpty() ? CompensationResult.ok() : CompensationResult.failed(failures);
    }

    /** 取消扫尾：释放光驱/执行权，但不把任务改为 FAILED、不发失败告警。 */
    public void onCancelled(TaskId taskId, DriveId driveId, String reason) {
        Optional<Task> taskOpt = taskRepository.getById(taskId);
        DriveId targetDrive = driveId != null ? driveId : taskOpt.map(Task::getDriveId).orElse(null);
        if (targetDrive != null) {
            safeReleaseDrive(targetDrive, taskId);
        }
        releaseLock(taskId);
        log.info("[Compensation] cancelled | taskId={}, reason={}", taskId.value(), reason);
    }

    public void onFailure(TaskId taskId, DriveId driveId, String errorCode, String reason) {
        Optional<Task> taskOpt = taskRepository.getById(taskId);
        DriveId targetDrive = driveId != null ? driveId : taskOpt.map(Task::getDriveId).orElse(null);
        if (targetDrive != null) {
            safeReleaseDrive(targetDrive, taskId);
        }
        taskOpt.ifPresent(task -> {
            task.fail(errorCode, reason);
            taskRepository.update(task);
            flush(task);
        });
        releaseLock(taskId);
        alarmService.raiseAlarm("TASK_FAILED", taskId, DEMO_DEVICE.value(), errorCode + ": " + reason);
    }

    /**
     * 按阶段安全释放光驱：无盘才 ForceReleaseDrive；有盘则发 MarkDiscAbnormal，保持 currentDiscId 不变。
     */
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
                    .reason("补偿:光驱内仍有盘").build());
            log.warn("[Compensation] drive still holds disc, keep currentDiscId | driveId={}, discId={}",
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
