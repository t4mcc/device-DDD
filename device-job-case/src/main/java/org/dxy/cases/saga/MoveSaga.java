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
import org.dxy.domain.event.task.DiscAndDriveAssignedEvent;
import org.dxy.domain.model.aggregate.Aggregate;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.aggregate.RobotArm;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.RobotId;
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

/**
 * 事件驱动移盘 Saga（MOVE）。
 * <p>三层分工：</p>
 * <ul>
 *   <li>聚合根：每个动作只校验自身状态（{@code RobotArm.pickDisc}、{@code Magazine.open}…）；</li>
 *   <li>领域服务 {@link DiscMovePlanner}：跨聚合前置条件 + 步骤序列；</li>
 *   <li>本类（应用层）：加载聚合、取计划、逐步调聚合行为 + {@link DeviceExecution}（PLC）、保存、失败处理。</li>
 * </ul>
 * <p>计划驱动：每完成一个动作（聚合发布完成事件），就推进到计划的下一步。</p>
 */
@Slf4j
@Component
public class MoveSaga implements EventListener<DiscAndDriveAssignedEvent> {

    private static final DeviceId DEMO_DEVICE = DeviceId.builder().value(1L).build();
    private static final RobotId DEMO_ROBOT = RobotId.builder().value(1L).build();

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
        stateStore.put(state);
        state.setDeviceId(DEMO_DEVICE);
        state.setRobotId(DEMO_ROBOT);
        state.setStep(TransferStep.LOCK);
        Device device = deviceRepository.load(DEMO_DEVICE);
        device.acquireLock(state.getTaskId());
        save(device);
    }

    @Subscribe
    @Override
    public void on(DiscAndDriveAssignedEvent event) {
        // move 无资源分配阶段
    }

    @Subscribe
    public void on(DeviceLockAcquiredEvent e) {
        SagaState s = state(e.taskId());
        if (s == null) return;
        Disc disc = discRepository.getById(s.getDiscId());
        if (disc == null) {
            compensationPolicy.onFailure(s.getTaskId(), s.getDriveId(), "DISC_NOT_FOUND", "光盘不存在");
            return;
        }
        if (disc.getStatus() == DiscStatus.IN_DRIVE) {
            // 归还场景：光盘已在光驱，无需 bind，直接规划
            s.setSourceLocation(null);
            planAndRun(s, disc);
            return;
        }
        if (!disc.bind(s.getTaskId())) {
            save(disc);
            return;
        }
        save(disc); // 发布 DiscBound
    }

    @Subscribe
    public void on(DiscBoundEvent e) {
        SagaState s = state(e.taskId());
        if (s == null) return;
        planAndRun(s, discRepository.getById(s.getDiscId()));
    }

    // ── 计划驱动执行 ──────────────────────────────────────────

    private void planAndRun(SagaState s, Disc disc) {
        try {
            RobotArm robot = robot();
            Device device = deviceRepository.load(DEMO_DEVICE);
            MovePlan plan;
            if (disc.getStatus() == DiscStatus.IN_DRIVE) {
                Drive sourceDrive = driveRepository.getById(disc.getCurrentDriveId());
                plan = planner.planReturn(disc, sourceDrive, robot,
                        magazine(s.getHomeLocation()), device, s.getHomeLocation());
            } else if (s.getDriveId() != null) {
                plan = planner.planLoad(disc, magazine(s.getSourceLocation()), robot,
                        driveRepository.getById(s.getDriveId()), device);
            } else {
                plan = planner.planMove(disc, magazine(s.getSourceLocation()), robot,
                        magazine(s.getHomeLocation()), device, s.getHomeLocation());
            }
            s.setMovePlan(plan);
            log.info("[MoveSaga] plan | taskId={}, kind={}, steps={}",
                    s.getTaskId().value(), plan.getKind(), plan.getSteps());
            runNext(s);
        } catch (RuntimeException ex) {
            log.error("[MoveSaga] plan failed | taskId={}", s.getTaskId().value(), ex);
            compensationPolicy.onFailure(s.getTaskId(), s.getDriveId(),
                    "MOVE_PLAN_INVALID", ex.getMessage());
        }
    }

    /** 执行计划中的下一步；动作完成事件会再次进入这里。 */
    private void runNext(SagaState s) {
        MovePlan plan = s.getMovePlan();
        if (plan == null) return;
        if (plan.isDone()) {
            complete(s);
            return;
        }
        MoveStep step = plan.current();
        plan.advance(); // 先推进，动作同步发布事件时会重新进入
        perform(s, plan, step);
    }

    private void perform(SagaState s, MovePlan plan, MoveStep step) {
        TaskId taskId = s.getTaskId();
        switch (step) {
            case ROTATE_TO_SOURCE -> rotateDrumTo(taskId, plan.getSourceLocation().column());
            case OPEN_SOURCE -> {
                Magazine magazine = magazine(plan.getSourceLocation());
                magazine.open(taskId);
                save(magazine);
            }
            case PICK_DISC -> {
                if (plan.getKind() == MovePlan.Kind.RETURN) {
                    stateSyncPolicy.onDiscPickedFromDrive(taskId, s.getDiscId(), plan.getSourceDriveId());
                }
                RobotArm robot = robot();
                robot.pickDisc(taskId, s.getDiscId(), plan.getSourceLocation());
                save(robot);
            }
            case CLOSE_SOURCE -> {
                stateSyncPolicy.onDiscPicked(taskId, s.getDiscId(),
                        magazine(plan.getSourceLocation()), plan.getSourceLocation().discIndex());
                Magazine magazine = magazine(plan.getSourceLocation());
                magazine.close(taskId);
                save(magazine);
            }
            case CARRY_TO_TARGET -> {
                int z = plan.getKind() == MovePlan.Kind.LOAD
                        ? driveZ(plan.getTargetDriveId())
                        : plan.getTargetLocation().layer() * 100;
                deviceExecution.carryMove(s.getRobotId(), z);
                RobotArm robot = robot();
                robot.carryMove(s.getDeviceId().value(), taskId, s.getDiscId(), z);
                save(robot);
            }
            case EJECT_TRAY -> {
                Drive drive = drive(plan.getKind() == MovePlan.Kind.RETURN
                        ? plan.getSourceDriveId() : plan.getTargetDriveId());
                drive.ejectTray(taskId);
                save(drive);
            }
            case PLACE_DISC -> {
                RobotArm robot = robot();
                if (plan.getKind() == MovePlan.Kind.LOAD) {
                    robot.placeDisc(taskId, s.getDiscId(), LocationType.DRIVE,
                            plan.getTargetDriveId().value());
                } else {
                    robot.placeDisc(taskId, s.getDiscId(), LocationType.SLOT,
                            (long) plan.getTargetLocation().discIndex());
                }
                save(robot);
            }
            case RETRACT_TRAY -> {
                if (plan.getKind() == MovePlan.Kind.LOAD) {
                    stateSyncPolicy.onDiscPlacedToDrive(taskId, s.getDiscId(), plan.getTargetDriveId());
                    Drive drive = drive(plan.getTargetDriveId());
                    drive.retractTray(taskId);
                    save(drive);
                } else {
                    Drive drive = drive(plan.getSourceDriveId());
                    drive.retractTray(taskId);
                    save(drive);
                }
            }
            case ROTATE_TO_TARGET -> rotateDrumTo(taskId, plan.getTargetLocation().column());
            case OPEN_TARGET -> {
                Magazine magazine = magazine(plan.getTargetLocation());
                magazine.open(taskId);
                save(magazine);
            }
            case CLOSE_TARGET -> {
                stateSyncPolicy.onDiscPlacedToSlot(taskId, s.getDiscId(),
                        magazine(plan.getTargetLocation()), plan.getTargetLocation());
                Magazine magazine = magazine(plan.getTargetLocation());
                magazine.close(taskId);
                save(magazine);
            }
        }
    }

    private void complete(SagaState s) {
        taskRepository.getById(s.getTaskId()).ifPresent(task -> {
            task.complete("MOVED");
            taskRepository.update(task);
            flush(task);
        });
    }

    // ── 动作完成事件 → 推进计划 ────────────────────────────────

    @Subscribe
    public void on(DrumRotatedEvent e) { runIfMove(e.taskId()); }

    @Subscribe
    public void on(MagazineOpenedEvent e) { runIfMove(e.taskId()); }

    @Subscribe
    public void on(DiscPickedEvent e) { runIfMove(e.taskId()); }

    @Subscribe
    public void on(MagazineClosedEvent e) { runIfMove(e.taskId()); }

    @Subscribe
    public void on(DiscMovedEvent e) { runIfMove(e.taskId()); }

    @Subscribe
    public void on(TrayEjectedEvent e) { runIfMove(e.taskId()); }

    @Subscribe
    public void on(DiscPlacedEvent e) { runIfMove(e.taskId()); }

    @Subscribe
    public void on(TrayRetractedEvent e) { runIfMove(e.taskId()); }

    private void runIfMove(TaskId taskId) {
        SagaState s = state(taskId);
        if (s != null) {
            runNext(s);
        }
    }

    // ── 辅助 ──────────────────────────────────────────────────

    private SagaState state(TaskId taskId) {
        SagaState s = stateStore.get(taskId);
        return (s != null && s.getTaskType() == TaskType.MOVE) ? s : null;
    }

    private RobotArm robot() {
        return robotArmRepository.getById(DEMO_ROBOT);
    }

    private Magazine magazine(DiscPosition pos) {
        return magazineRepository.getById(MagazineId.builder().value((long) pos.slot()).build());
    }

    private Drive drive(DriveId driveId) {
        return driveRepository.getById(driveId);
    }

    private int driveZ(DriveId driveId) {
        return driveId.value().intValue() * 100;
    }

    /** 转筒旋转：把目标列转到对准机械手的位置。 */
    private void rotateDrumTo(TaskId taskId, Integer column) {
        Device device = deviceRepository.load(DEMO_DEVICE);
        device.rotateDrum(taskId, column);
        save(device);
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
