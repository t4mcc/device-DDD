package org.dxy.cases.process.move;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.listener.EventListener;
import org.dxy.cases.policy.CompensationPolicy;
import org.dxy.cases.process.ProcessInstance;
import org.dxy.cases.process.ProcessStateStore;
import org.dxy.cases.process.ProcessStatus;
import org.dxy.cases.saga.SagaState;
import org.dxy.domain.event.device.DeviceLockAcquiredEvent;
import org.dxy.domain.event.device.DeviceLockRejectedEvent;
import org.dxy.domain.event.device.DrumRotatedEvent;
import org.dxy.domain.event.disc.DiscBindingFailedEvent;
import org.dxy.domain.event.disc.DiscBoundEvent;
import org.dxy.domain.event.drive.TrayEjectedEvent;
import org.dxy.domain.event.drive.TrayRetractedEvent;
import org.dxy.domain.event.magazine.MagazineClosedEvent;
import org.dxy.domain.event.magazine.MagazineOpenedEvent;
import org.dxy.domain.event.robot.DiscMovedEvent;
import org.dxy.domain.event.robot.DiscPickedEvent;
import org.dxy.domain.event.robot.DiscPlacedEvent;
import org.dxy.domain.event.task.TaskCompletedEvent;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.domain.service.DiscMoveService;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/**
 * MOVE（装盘）Process Manager。
 * <p>事件只负责"唤醒"流程；状态推进、在途动作、补偿全部由
 * {@link org.dxy.cases.process.ProcessManager} 统一处理。</p>
 */
@Slf4j
@Component
public class MoveProcessManager extends org.dxy.cases.process.ProcessManager
        implements EventListener<DeviceLockAcquiredEvent> {

    private final MoveProcessDefinition definition;
    private final DiscMoveService discMoveService = new DiscMoveService();
    private final DeviceRepository deviceRepository;
    private final MagazineRepository magazineRepository;
    private final DriveRepository driveRepository;
    private final DiscRepository discRepository;
    private final TaskRepository taskRepository;

    public MoveProcessManager(ProcessStateStore stateStore,
                              CompensationPolicy compensationPolicy,
                              EventBus eventBus,
                              MoveProcessDefinition definition,
                              DeviceRepository deviceRepository,
                              MagazineRepository magazineRepository,
                              DriveRepository driveRepository,
                              DiscRepository discRepository,
                              TaskRepository taskRepository) {
        super(stateStore, compensationPolicy, eventBus);
        this.definition = definition;
        this.deviceRepository = deviceRepository;
        this.magazineRepository = magazineRepository;
        this.driveRepository = driveRepository;
        this.discRepository = discRepository;
        this.taskRepository = taskRepository;
    }

    @Override
    protected org.dxy.cases.process.ProcessDefinition definition() {
        return definition;
    }

    /**
     * 由 TaskDispatcher 启动：先做跨聚合前置校验，再创建流程实例。
     */
    public void start(SagaState state) {
        if (state.getDeviceId() == null) {
            throw new IllegalStateException("SagaState 缺少设备，无法启动装盘流程");
        }
        if (state.getDriveId() == null) {
            compensationPolicy.onFailure(state.getTaskId(), null, "MOVE_UNSUPPORTED",
                    "Process Manager 当前只支持装盘（槽位 → 光驱）");
            return;
        }
        try {
            validate(state);
        } catch (RuntimeException ex) {
            log.error("[MoveProcessManager] plan invalid | taskId={}", state.getTaskId().value(), ex);
            compensationPolicy.onFailure(state.getTaskId(), state.getDriveId(),
                    "MOVE_PLAN_INVALID", ex.getMessage());
            return;
        }

        ProcessInstance instance = ProcessInstance.builder()
                .processId(state.getTaskId().value())
                .definitionKey(definition().key())
                .currentState(definition().initialState())
                .status(ProcessStatus.RUNNING)
                .context(contextOf(state))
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
        task.complete("MOVED");
        taskRepository.update(task);
        for (org.dxy.domain.event.DomainEvent event : task.pullEvents()) {
            eventBus.post(event);
        }
    }

    // ── 动作完成事件：只唤醒 PM，不在这里做状态判断 ──────────────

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

    // ── 失败事件：结束流程并触发补偿 ─────────────────────────────

    @Subscribe
    public void on(DeviceLockRejectedEvent event) {
        failByTask(event.taskId(), "DEVICE_LOCK_REJECTED",
                "设备执行权被占用，当前持有者=" + (event.currentOwner() != null ? event.currentOwner().value() : null));
    }

    @Subscribe
    public void on(DiscBindingFailedEvent event) {
        failByTask(event.taskId(), event.errorCode(), event.reason());
    }

    private void failByTask(TaskId taskId, String code, String reason) {
        ProcessInstance instance = stateStore.get(taskId.value());
        if (instance == null || instance.getStatus() != ProcessStatus.RUNNING) {
            return;
        }
        fail(instance, code, reason);
    }

    private void validate(SagaState state) {
        Device device = deviceRepository.load(state.getDeviceId());
        if (device == null) {
            throw new IllegalStateException("设备不存在: " + state.getDeviceId().value());
        }
        Disc disc = discRepository.getById(state.getDiscId());
        Magazine source = magazine(state.getSourceLocation());
        Drive target = driveRepository.getById(state.getDriveId());
        discMoveService.planLoad(disc, source, device.getRobot(), target, device, state.getSourceLocation());
    }

    private Magazine magazine(DiscPosition position) {
        if (position == null) {
            throw new IllegalStateException("光盘不在盘匣槽位");
        }
        Magazine magazine = magazineRepository.findByCoordinate(
                position.column(), position.layer(), position.slot());
        if (magazine == null) {
            throw new IllegalStateException("盘匣不存在: "
                    + position.column() + "/" + position.layer() + "/" + position.slot());
        }
        return magazine;
    }

    private Map<String, Object> contextOf(SagaState state) {
        Map<String, Object> context = new HashMap<>();
        context.put("taskId", state.getTaskId().value());
        context.put("deviceId", state.getDeviceId().value());
        context.put("discId", state.getDiscId() != null ? state.getDiscId().value() : null);
        context.put("driveId", state.getDriveId() != null ? state.getDriveId().value() : null);
        context.put("sourceLocation", org.dxy.cases.process.ProcessContext.formatPosition(state.getSourceLocation()));
        context.put("homeLocation", org.dxy.cases.process.ProcessContext.formatPosition(state.getHomeLocation()));
        return context;
    }
}
