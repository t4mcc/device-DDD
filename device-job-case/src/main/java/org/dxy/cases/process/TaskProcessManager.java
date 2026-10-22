package org.dxy.cases.process;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.listener.EventListener;
import org.dxy.cases.policy.CompensationPolicy;
import org.dxy.domain.event.device.DeviceLockAcquiredEvent;
import org.dxy.domain.event.device.DeviceLockRejectedEvent;
import org.dxy.domain.event.device.DrumRotatedEvent;
import org.dxy.domain.event.disc.DiscBindingFailedEvent;
import org.dxy.domain.event.disc.DiscBoundEvent;
import org.dxy.domain.event.drive.DriveReservationFailedEvent;
import org.dxy.domain.event.drive.DriveReservedEvent;
import org.dxy.domain.event.drive.TrayEjectedEvent;
import org.dxy.domain.event.drive.TrayRetractedEvent;
import org.dxy.domain.event.exec.BurnCompletedEvent;
import org.dxy.domain.event.exec.BurnFailedEvent;
import org.dxy.domain.event.exec.MigrationCompletedEvent;
import org.dxy.domain.event.exec.MigrationFailedEvent;
import org.dxy.domain.event.exec.ScanCompletedEvent;
import org.dxy.domain.event.exec.ScanFailedEvent;
import org.dxy.domain.event.magazine.MagazineClosedEvent;
import org.dxy.domain.event.magazine.MagazineOpenedEvent;
import org.dxy.domain.event.robot.DiscDropAbnormalEvent;
import org.dxy.domain.event.robot.DiscMoveFailedEvent;
import org.dxy.domain.event.robot.DiscMovedEvent;
import org.dxy.domain.event.robot.DiscPickedEvent;
import org.dxy.domain.event.robot.DiscPlacedEvent;
import org.dxy.domain.event.robot.ReturnFailedEvent;
import org.dxy.domain.event.task.TaskCancelledEvent;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.TaskRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/**
 * 四类长流程任务的统一 Process Manager。
 * <p>按 TaskType 从 {@link ProcessDefinitionRegistry} 选择流程定义；事件只负责唤醒 PM，
 * 状态推进、取消、超时、重试与补偿全部由 PM 统一处理。</p>
 */
@Slf4j
@Component
public class TaskProcessManager extends ProcessManager
        implements EventListener<DeviceLockAcquiredEvent> {

    private final ProcessDefinitionRegistry registry;
    private final TaskRepository taskRepository;

    public TaskProcessManager(ProcessStateStore stateStore,
                              CompensationPolicy compensationPolicy,
                              EventBus eventBus,
                              ProcessDefinitionRegistry registry,
                              TaskRepository taskRepository) {
        super(stateStore, compensationPolicy, eventBus);
        this.registry = registry;
        this.taskRepository = taskRepository;
    }

    @Override
    protected ProcessDefinition definitionFor(ProcessInstance instance) {
        return registry.forKey(instance.getDefinitionKey());
    }

    /** 统一启动入口：按 TaskType 选择流程定义。 */
    public void start(ProcessStartContext context) {
        ProcessDefinition definition = registry.forTaskType(context.getTaskType());
        if (definition == null) {
            throw new IllegalArgumentException("未注册流程定义: " + context.getTaskType());
        }
        try {
            definition.validate(context);
        } catch (RuntimeException ex) {
            log.error("[TaskProcessManager] validation failed | taskId={}, type={}",
                    context.getTaskId().value(), context.getTaskType(), ex);
            compensationPolicy.onFailure(context.getTaskId(), context.getDriveId(),
                    "PROCESS_VALIDATION_FAILED", ex.getMessage());
            return;
        }
        ProcessInstance instance = ProcessInstance.builder()
                .processId(context.getTaskId().value())
                .definitionKey(definition.key())
                .currentState(definition.initialState())
                .status(ProcessStatus.RUNNING)
                .maxRetries(definition.maxRetries())
                .cancelRequested(false)
                .context(contextOf(context))
                .compensationLog(new ArrayList<>())
                .build();
        super.start(instance);
    }

    @Override
    protected void onProcessCompleted(ProcessInstance instance) {
        Task task = taskRepository.getById(TaskId.builder().value(instance.getProcessId()).build()).orElse(null);
        if (task == null) {
            throw new IllegalStateException("任务不存在: " + instance.getProcessId());
        }
        task.complete("SUCCESS");
        taskRepository.update(task);
        for (org.dxy.domain.event.DomainEvent event : task.pullEvents()) {
            eventBus.post(event);
        }
    }

    // ── 完成事件 → 唤醒 PM ──────────────────────────────────────

    @Override
    @Subscribe
    public void on(DeviceLockAcquiredEvent event) {
        onCompleted(event.taskId(), event.getClass().getSimpleName());
    }

    @Subscribe
    public void on(DiscBoundEvent event) {
        onCompleted(event.taskId(), event.getClass().getSimpleName());
    }

    @Subscribe
    public void on(DriveReservedEvent event) {
        onCompleted(event.taskId(), event.getClass().getSimpleName());
    }

    @Subscribe
    public void on(DrumRotatedEvent event) {
        onCompleted(event.taskId(), event.getClass().getSimpleName());
    }

    @Subscribe
    public void on(MagazineOpenedEvent event) {
        onCompleted(event.taskId(), event.getClass().getSimpleName());
    }

    @Subscribe
    public void on(DiscPickedEvent event) {
        onCompleted(event.taskId(), event.getClass().getSimpleName());
    }

    @Subscribe
    public void on(MagazineClosedEvent event) {
        onCompleted(event.taskId(), event.getClass().getSimpleName());
    }

    @Subscribe
    public void on(DiscMovedEvent event) {
        onCompleted(event.taskId(), event.getClass().getSimpleName());
    }

    @Subscribe
    public void on(TrayEjectedEvent event) {
        onCompleted(event.taskId(), event.getClass().getSimpleName());
    }

    @Subscribe
    public void on(DiscPlacedEvent event) {
        onCompleted(event.taskId(), event.getClass().getSimpleName());
    }

    @Subscribe
    public void on(TrayRetractedEvent event) {
        onCompleted(event.taskId(), event.getClass().getSimpleName());
    }

    @Subscribe
    public void on(BurnCompletedEvent event) {
        onCompleted(event.taskId(), event.getClass().getSimpleName());
    }

    @Subscribe
    public void on(ScanCompletedEvent event) {
        onCompleted(event.taskId(), event.getClass().getSimpleName());
    }

    @Subscribe
    public void on(MigrationCompletedEvent event) {
        onCompleted(event.taskId(), event.getClass().getSimpleName());
    }

    // ── 取消 ────────────────────────────────────────────────────

    @Subscribe
    public void on(TaskCancelledEvent event) {
        ProcessInstance instance = stateStore.get(event.taskId().value());
        if (instance != null) {
            cancel(instance, event.reason());
        }
    }

    // ── 失败事件 → 结束流程并补偿 ───────────────────────────────

    @Subscribe
    public void on(DeviceLockRejectedEvent event) {
        failByTask(event.taskId(), "DEVICE_LOCK_REJECTED",
                "设备执行权被占用，当前持有者=" + (event.currentOwner() != null ? event.currentOwner().value() : null));
    }

    @Subscribe
    public void on(DiscBindingFailedEvent event) {
        failByTask(event.taskId(), event.errorCode(), event.reason());
    }

    @Subscribe
    public void on(DriveReservationFailedEvent event) {
        failByTask(event.taskId(), event.errorCode(), event.reason());
    }

    @Subscribe
    public void on(BurnFailedEvent event) {
        failByTask(event.taskId(), event.errorCode(), event.reason());
    }

    @Subscribe
    public void on(ScanFailedEvent event) {
        failByTask(event.taskId(), event.errorCode(), event.reason());
    }

    @Subscribe
    public void on(MigrationFailedEvent event) {
        failByTask(event.taskId(), event.errorCode(), event.reason());
    }

    @Subscribe
    public void on(ReturnFailedEvent event) {
        failByTask(event.taskId(), event.errorCode(), event.reason());
    }

    @Subscribe
    public void on(DiscMoveFailedEvent event) {
        failByTask(event.taskId(), event.errorCode(), event.reason());
    }

    @Subscribe
    public void on(DiscDropAbnormalEvent event) {
        failByTask(event.taskId(), event.errorCode(), "掉盘/卡盘: " + event.abnormalPosition());
    }

    private void failByTask(TaskId taskId, String code, String reason) {
        ProcessInstance instance = stateStore.get(taskId.value());
        if (instance == null || instance.getStatus() != ProcessStatus.RUNNING) {
            return;
        }
        fail(instance, code, reason);
    }

    private Map<String, Object> contextOf(ProcessStartContext context) {
        Map<String, Object> map = new HashMap<>();
        map.put("taskId", context.getTaskId().value());
        map.put("taskType", context.getTaskType() != null ? context.getTaskType().name() : null);
        map.put("deviceId", context.getDeviceId() != null ? context.getDeviceId().value() : null);
        map.put("discId", context.getDiscId() != null ? context.getDiscId().value() : null);
        map.put("driveId", context.getDriveId() != null ? context.getDriveId().value() : null);
        map.put("sourceLocation", ProcessContext.formatPosition(context.getSourceLocation()));
        map.put("homeLocation", ProcessContext.formatPosition(context.getHomeLocation()));
        return map;
    }
}
