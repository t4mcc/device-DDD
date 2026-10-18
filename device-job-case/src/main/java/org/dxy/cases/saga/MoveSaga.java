package org.dxy.cases.saga;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.listener.EventListener;
import org.dxy.cases.policy.CompensationPolicy;
import org.dxy.cases.policy.StateSyncPolicy;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.event.device.DeviceLockAcquiredEvent;
import org.dxy.domain.event.device.DrumRotatedEvent;
import org.dxy.domain.event.disc.DiscBoundEvent;
import org.dxy.domain.event.drive.TrayEjectedEvent;
import org.dxy.domain.event.drive.TrayRetractedEvent;
import org.dxy.domain.event.magazine.MagazineClosedEvent;
import org.dxy.domain.event.magazine.MagazineOpenedEvent;
import org.dxy.domain.event.robot.DiscMovedEvent;
import org.dxy.domain.event.robot.DiscPickedEvent;
import org.dxy.domain.event.robot.DiscPlacedEvent;
import org.dxy.domain.model.aggregate.Aggregate;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.aggregate.RobotArm;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.CarryTarget;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.MotionTarget;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.DeviceExecution;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.domain.port.repository.RobotArmRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.domain.service.DiscMovePlanner;
import org.dxy.domain.service.MovePlan;
import org.dxy.domain.service.MoveStep;
import org.dxy.type.constant.DiscStatus;
import org.dxy.type.constant.LocationType;
import org.dxy.type.constant.TaskType;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/**
 * 事件驱动移盘 Saga（MOVE）。
 * <p>三层分工：聚合根守单步；{@link DiscMovePlanner} 负责跨聚合规划；
 * 本类负责加载聚合、执行计划、外部 IO、持久化与失败补偿。</p>
 * <p>推进协议：执行前记录 {@code inFlightStep}；只有完成事件校验通过后才推进计划，
 * 不再依赖“先 advance 再执行”。每步状态写穿 {@link SagaStateStore}，重启可恢复。</p>
 */
@Slf4j
@Component
public class MoveSaga implements EventListener<DeviceLockAcquiredEvent> {

    private final DiscMovePlanner planner = new DiscMovePlanner();

    private final DeviceRepository deviceRepository;
    private final RobotArmRepository robotArmRepository;
    private final MagazineRepository magazineRepository;
    private final DriveRepository driveRepository;
    private final DiscRepository discRepository;
    private final TaskRepository taskRepository;
    private final DeviceExecution deviceExecution;
    private final EventBus eventBus;
    private final StateSyncPolicy stateSyncPolicy;
    private final CompensationPolicy compensationPolicy;
    private final SagaStateStore stateStore;

    public MoveSaga(DeviceRepository deviceRepository,
                    RobotArmRepository robotArmRepository,
                    MagazineRepository magazineRepository,
                    DriveRepository driveRepository,
                    DiscRepository discRepository,
                    TaskRepository taskRepository,
                    DeviceExecution deviceExecution,
                    EventBus eventBus,
                    StateSyncPolicy stateSyncPolicy,
                    CompensationPolicy compensationPolicy,
                    SagaStateStore stateStore) {
        this.deviceRepository = deviceRepository;
        this.robotArmRepository = robotArmRepository;
        this.magazineRepository = magazineRepository;
        this.driveRepository = driveRepository;
        this.discRepository = discRepository;
        this.taskRepository = taskRepository;
        this.deviceExecution = deviceExecution;
        this.eventBus = eventBus;
        this.stateSyncPolicy = stateSyncPolicy;
        this.compensationPolicy = compensationPolicy;
        this.stateStore = stateStore;
    }

    public void start(SagaState state) {
        if (state.getDeviceId() == null || state.getRobotId() == null) {
            throw new IllegalStateException("SagaState 缺少设备/机械手，无法启动移盘 Saga");
        }
        state.setStatus(SagaStatus.RUNNING);
        state.setStep(TransferStep.LOCK);
        stateStore.put(state);
        Device device = deviceRepository.load(state.getDeviceId());
        device.acquireLock(state.getTaskId());
        save(device);
    }

    @Override
    @Subscribe
    public void on(DeviceLockAcquiredEvent e) {
        SagaState s = state(e.taskId());
        if (s == null) return;
        Disc disc = discRepository.getById(s.getDiscId());
        if (disc == null) {
            fail(s, "DISC_NOT_FOUND", "光盘不存在");
            return;
        }
        if (disc.getStatus() == DiscStatus.IN_DRIVE) {
            s.setSourceLocation(null);
            planAndRun(s, disc);
            return;
        }
        if (!disc.bind(s.getTaskId())) {
            save(disc);
            return;
        }
        save(disc);
    }

    @Subscribe
    public void on(DiscBoundEvent e) {
        SagaState s = state(e.taskId());
        if (s == null) return;
        planAndRun(s, discRepository.getById(s.getDiscId()));
    }

    // ── 计划生成 ──────────────────────────────────────────────

    private void planAndRun(SagaState s, Disc disc) {
        try {
            MovePlan plan = buildPlan(s, disc);
            s.setMovePlan(plan);
            s.setNextStep(plan.current());
            s.setInFlightStep(null);
            s.setStatus(SagaStatus.RUNNING);
            s.setRetryCount(0);
            s.setLastError(null);
            persist(s);
            log.info("[MoveSaga] plan | taskId={}, kind={}, steps={}",
                    s.getTaskId().value(), plan.getKind(), plan.getSteps());
            runNext(s);
        } catch (RuntimeException ex) {
            log.error("[MoveSaga] plan failed | taskId={}", s.getTaskId().value(), ex);
            fail(s, "MOVE_PLAN_INVALID", ex.getMessage());
        }
    }

    private MovePlan buildPlan(SagaState s, Disc disc) {
        RobotArm robot = robot(s);
        Device device = deviceRepository.load(s.getDeviceId());
        if (disc.getStatus() == DiscStatus.IN_DRIVE) {
            Drive sourceDrive = driveRepository.getById(disc.getCurrentDriveId());
            return planner.planReturn(disc, sourceDrive, robot,
                    magazine(s.getHomeLocation()), device, s.getHomeLocation());
        }
        if (s.getDriveId() != null) {
            return planner.planLoad(disc, magazine(s.getSourceLocation()), robot,
                    driveRepository.getById(s.getDriveId()), device);
        }
        return planner.planMove(disc, magazine(s.getSourceLocation()), robot,
                magazine(s.getHomeLocation()), device, s.getHomeLocation());
    }

    // ── 计划推进（完成事件驱动） ───────────────────────────────

    private void runNext(SagaState s) {
        MovePlan plan = s.getMovePlan();
        if (plan == null || s.getInFlightStep() != null) {
            return;
        }
        if (plan.isDone()) {
            complete(s);
            return;
        }
        MoveStep step = plan.current();
        s.setInFlightStep(step);
        s.setNextStep(step);
        s.setStatus(SagaStatus.RUNNING);
        persist(s);
        try {
            perform(s, plan, step);
        } catch (RuntimeException ex) {
            onStepFailure(s, plan, step, ex);
        }
    }

    private void perform(SagaState s, MovePlan plan, MoveStep step) {
        TaskId taskId = s.getTaskId();
        switch (step) {
            case ROTATE_TO_SOURCE -> {
                require(plan.getSourceLocation() != null, step, "缺少源槽位");
                rotateDrumTo(s, plan.getSourceLocation().column());
            }
            case OPEN_SOURCE -> {
                require(plan.getSourceLocation() != null, step, "缺少源槽位");
                Magazine magazine = magazine(plan.getSourceLocation());
                magazine.open(taskId);
                save(magazine);
            }
            case PICK_DISC -> {
                if (plan.getKind() == MovePlan.Kind.RETURN) {
                    require(plan.getSourceDriveId() != null, step, "缺少源光驱");
                    stateSyncPolicy.onDiscPickedFromDrive(taskId, s.getDiscId(), plan.getSourceDriveId());
                }
                RobotArm robot = robot(s);
                robot.pickDisc(taskId, s.getDiscId(), plan.getSourceLocation());
                save(robot);
            }
            case CLOSE_SOURCE -> {
                require(plan.getSourceLocation() != null, step, "缺少源槽位");
                stateSyncPolicy.onDiscPicked(taskId, s.getDiscId(),
                        magazine(plan.getSourceLocation()), plan.getSourceLocation().discIndex());
                Magazine magazine = magazine(plan.getSourceLocation());
                magazine.close(taskId);
                save(magazine);
            }
            case CARRY_TO_TARGET -> {
                Device device = deviceRepository.load(s.getDeviceId());
                require(device != null, step, "设备不存在");
                CarryTarget target;
                if (plan.getKind() == MovePlan.Kind.LOAD) {
                    require(plan.getTargetDriveId() != null, step, "缺少目标光驱");
                    target = CarryTarget.toDrive(s.getDeviceId(), plan.getTargetDriveId());
                } else {
                    require(plan.getTargetLocation() != null, step, "缺少目标槽位");
                    target = CarryTarget.toSlot(s.getDeviceId(), plan.getTargetLocation());
                }
                MotionTarget motion = device.motionTo(target);
                deviceExecution.carryMove(s.getRobotId(), motion);
                RobotArm robot = robot(s);
                robot.carryMove(s.getDeviceId().value(), taskId, s.getDiscId(), motion);
                save(robot);
            }
            case EJECT_TRAY -> {
                require(plan.getKind() != MovePlan.Kind.MOVE, step, "库内移库无光驱动作");
                DriveId driveId = plan.getKind() == MovePlan.Kind.RETURN
                        ? plan.getSourceDriveId() : plan.getTargetDriveId();
                require(driveId != null, step, "缺少光驱");
                Drive drive = drive(driveId);
                drive.ejectTray(taskId);
                save(drive);
            }
            case PLACE_DISC -> {
                RobotArm robot = robot(s);
                if (plan.getKind() == MovePlan.Kind.LOAD) {
                    require(plan.getTargetDriveId() != null, step, "缺少目标光驱");
                    robot.placeDisc(taskId, s.getDiscId(), LocationType.DRIVE,
                            plan.getTargetDriveId().value());
                } else {
                    require(plan.getTargetLocation() != null, step, "缺少目标槽位");
                    robot.placeDisc(taskId, s.getDiscId(), LocationType.SLOT,
                            (long) plan.getTargetLocation().discIndex());
                }
                save(robot);
            }
            case RETRACT_TRAY -> {
                if (plan.getKind() == MovePlan.Kind.LOAD) {
                    require(plan.getTargetDriveId() != null, step, "缺少目标光驱");
                    stateSyncPolicy.onDiscPlacedToDrive(taskId, s.getDiscId(), plan.getTargetDriveId());
                    Drive drive = drive(plan.getTargetDriveId());
                    drive.retractTray(taskId);
                    save(drive);
                } else {
                    require(plan.getSourceDriveId() != null, step, "缺少源光驱");
                    Drive drive = drive(plan.getSourceDriveId());
                    drive.retractTray(taskId);
                    save(drive);
                }
            }
            case ROTATE_TO_TARGET -> {
                require(plan.getTargetLocation() != null, step, "缺少目标槽位");
                rotateDrumTo(s, plan.getTargetLocation().column());
            }
            case OPEN_TARGET -> {
                require(plan.getTargetLocation() != null, step, "缺少目标槽位");
                Magazine magazine = magazine(plan.getTargetLocation());
                magazine.open(taskId);
                save(magazine);
            }
            case CLOSE_TARGET -> {
                require(plan.getTargetLocation() != null, step, "缺少目标槽位");
                stateSyncPolicy.onDiscPlacedToSlot(taskId, s.getDiscId(),
                        magazine(plan.getTargetLocation()), plan.getTargetLocation());
                Magazine magazine = magazine(plan.getTargetLocation());
                magazine.close(taskId);
                save(magazine);
            }
        }
    }

    private void onCompleted(TaskId taskId, MoveStep... expected) {
        SagaState s = state(taskId);
        if (s == null || s.getInFlightStep() == null) {
            return;
        }
        MoveStep inFlight = s.getInFlightStep();
        if (Arrays.stream(expected).noneMatch(step -> step == inFlight)) {
            log.warn("[MoveSaga] unexpected completion | taskId={}, inFlight={}, expected={}",
                    taskId.value(), inFlight, Arrays.toString(expected));
            return;
        }
        s.setInFlightStep(null);
        s.setRetryCount(0);
        if (s.getMovePlan() != null) {
            s.getMovePlan().advance();
            s.setNextStep(s.getMovePlan().current());
        }
        persist(s);
        runNext(s);
    }

    private void onStepFailure(SagaState s, MovePlan plan, MoveStep step, RuntimeException ex) {
        log.error("[MoveSaga] step failed | taskId={}, step={}", s.getTaskId().value(), step, ex);
        s.setStatus(SagaStatus.FAILED);
        s.setLastError(step + ": " + ex.getMessage());
        persist(s);
        DriveId driveId = plan.getTargetDriveId() != null ? plan.getTargetDriveId() : plan.getSourceDriveId();
        try {
            compensationPolicy.onFailure(s.getTaskId(), driveId, "MOVE_STEP_FAILED:" + step, ex.getMessage());
        } catch (RuntimeException compensationError) {
            log.error("[MoveSaga] compensation failed | taskId={}", s.getTaskId().value(), compensationError);
            s.setStatus(SagaStatus.MANUAL_REQUIRED);
            s.setLastError("compensation failed: " + compensationError.getMessage());
            persist(s);
        }
    }

    private void fail(SagaState s, String errorCode, String reason) {
        s.setStatus(SagaStatus.FAILED);
        s.setLastError(errorCode + ": " + reason);
        persist(s);
        compensationPolicy.onFailure(s.getTaskId(), s.getDriveId(), errorCode, reason);
    }

    private void complete(SagaState s) {
        Task task = taskRepository.getById(s.getTaskId()).orElse(null);
        if (task == null) {
            log.error("[MoveSaga] task not found at completion | taskId={}", s.getTaskId().value());
            markManualRequired(s, "任务不存在，无法完成");
            return;
        }
        task.complete("MOVED");
        taskRepository.update(task);
        s.setStatus(SagaStatus.COMPLETED);
        s.setInFlightStep(null);
        s.setNextStep(null);
        persist(s);
        flush(task);
        stateStore.remove(s.getTaskId());
    }

    // ── 重启恢复入口（由 app 层启动监听调用） ─────────────────

    public void resume(SagaState state) {
        if (state == null) {
            return;
        }
        if (state.getInFlightStep() != null) {
            markManualRequired(state, "重启时存在未完成步骤: " + state.getInFlightStep());
            return;
        }
        if (state.getMovePlan() == null) {
            markManualRequired(state, "缺少可恢复的移盘计划");
            return;
        }
        log.info("[MoveSaga] resume | taskId={}, nextStep={}",
                state.getTaskId().value(), state.getNextStep());
        try {
            runNext(state);
        } catch (RuntimeException ex) {
            markManualRequired(state, "恢复执行失败: " + ex.getMessage());
        }
    }

    public void markManualRequired(SagaState state, String reason) {
        log.error("[MoveSaga] manual required | taskId={}, reason={}", state.getTaskId().value(), reason);
        state.setStatus(SagaStatus.MANUAL_REQUIRED);
        state.setLastError(reason);
        persist(state);
        try {
            compensationPolicy.onFailure(state.getTaskId(), state.getDriveId(), "MANUAL_REQUIRED", reason);
        } catch (RuntimeException ex) {
            log.error("[MoveSaga] manual-required cleanup failed | taskId={}", state.getTaskId().value(), ex);
        }
    }

    // ── 动作完成事件 → 校验并推进 ─────────────────────────────

    @Subscribe
    public void on(DrumRotatedEvent e) {
        onCompleted(e.taskId(), MoveStep.ROTATE_TO_SOURCE, MoveStep.ROTATE_TO_TARGET);
    }

    @Subscribe
    public void on(MagazineOpenedEvent e) {
        onCompleted(e.taskId(), MoveStep.OPEN_SOURCE, MoveStep.OPEN_TARGET);
    }

    @Subscribe
    public void on(DiscPickedEvent e) {
        onCompleted(e.taskId(), MoveStep.PICK_DISC);
    }

    @Subscribe
    public void on(MagazineClosedEvent e) {
        onCompleted(e.taskId(), MoveStep.CLOSE_SOURCE, MoveStep.CLOSE_TARGET);
    }

    @Subscribe
    public void on(DiscMovedEvent e) {
        onCompleted(e.taskId(), MoveStep.CARRY_TO_TARGET);
    }

    @Subscribe
    public void on(TrayEjectedEvent e) {
        onCompleted(e.taskId(), MoveStep.EJECT_TRAY);
    }

    @Subscribe
    public void on(DiscPlacedEvent e) {
        onCompleted(e.taskId(), MoveStep.PLACE_DISC);
    }

    @Subscribe
    public void on(TrayRetractedEvent e) {
        onCompleted(e.taskId(), MoveStep.RETRACT_TRAY);
    }

    // ── 辅助 ──────────────────────────────────────────────────

    private SagaState state(TaskId taskId) {
        SagaState s = stateStore.get(taskId);
        return (s != null && s.getTaskType() == TaskType.MOVE) ? s : null;
    }

    private RobotArm robot(SagaState s) {
        return robotArmRepository.getById(s.getRobotId());
    }

    private Magazine magazine(DiscPosition pos) {
        Magazine magazine = magazineRepository.findByCoordinate(pos.column(), pos.layer(), pos.slot());
        if (magazine == null) {
            throw new IllegalStateException("盘匣不存在: " + pos.column() + "/" + pos.layer() + "/" + pos.slot());
        }
        return magazine;
    }

    private Drive drive(DriveId driveId) {
        return driveRepository.getById(driveId);
    }

    private void rotateDrumTo(SagaState s, Integer column) {
        Device device = deviceRepository.load(s.getDeviceId());
        device.rotateDrum(s.getTaskId(), column);
        save(device);
    }

    private void require(boolean condition, MoveStep step, String message) {
        if (!condition) {
            throw new IllegalStateException("步骤 " + step + " 非法: " + message);
        }
    }

    private void persist(SagaState state) {
        stateStore.save(state);
    }

    private void save(Aggregate aggregate) {
        if (aggregate instanceof Device d) {
            deviceRepository.save(d);
        } else if (aggregate instanceof RobotArm r) {
            robotArmRepository.save(r);
        } else if (aggregate instanceof Magazine m) {
            magazineRepository.save(m);
        } else if (aggregate instanceof Drive dr) {
            driveRepository.save(dr);
        } else if (aggregate instanceof Disc dc) {
            discRepository.save(dc);
        } else if (aggregate instanceof Task t) {
            taskRepository.update(t);
        }
        flush(aggregate);
    }

    private void flush(Aggregate aggregate) {
        for (DomainEvent event : aggregate.pullEvents()) {
            eventBus.post(event);
        }
    }
}
