package org.dxy.cases.saga;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.listener.EventListener;
import org.dxy.cases.policy.CompensationPolicy;
import org.dxy.cases.policy.StateSyncPolicy;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.event.device.DeviceLockAcquiredEvent;
import org.dxy.domain.event.disc.DiscBoundEvent;
import org.dxy.domain.event.drive.DriveReservedEvent;
import org.dxy.domain.event.drive.TrayEjectedEvent;
import org.dxy.domain.event.drive.TrayRetractedEvent;
import org.dxy.domain.event.magazine.MagazineClosedEvent;
import org.dxy.domain.event.magazine.MagazineOpenedEvent;
import org.dxy.domain.event.robot.DiscMovedEvent;
import org.dxy.domain.event.robot.DiscPickedEvent;
import org.dxy.domain.event.robot.DiscPlacedEvent;
import org.dxy.domain.event.robot.DiscReturnedEvent;
import org.dxy.domain.event.robot.ReturnStartedEvent;
import org.dxy.domain.event.task.DiscAndDriveAssignedEvent;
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
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.DeviceExecution;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.domain.port.repository.RobotArmRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.type.constant.LocationType;
import org.dxy.type.constant.TaskType;

/**
 * 事件驱动取盘→装载→执行→归还编排基类。
 * <p>不线性编排：每个 {@code @Subscribe} 方法只处理一个事件并按当前步骤推进到下一步，
 * 每一步都通过发布领域事件（Guava EventBus）触发后续步骤，实现解耦。</p>
 */
@Slf4j
public abstract class AbstractTransferSaga implements EventListener<DiscAndDriveAssignedEvent> {

    protected static final DeviceId DEMO_DEVICE = DeviceId.builder().value(1L).build();
    protected static final RobotId DEMO_ROBOT = RobotId.builder().value(1L).build();

    protected final DeviceRepository deviceRepository;
    protected final RobotArmRepository robotArmRepository;
    protected final MagazineRepository magazineRepository;
    protected final DriveRepository driveRepository;
    protected final DiscRepository discRepository;
    protected final TaskRepository taskRepository;
    protected final DeviceExecution deviceExecution;
    protected final EventBus eventBus;
    protected final StateSyncPolicy stateSyncPolicy;
    protected final CompensationPolicy compensationPolicy;
    protected final SagaStateStore stateStore;

    protected AbstractTransferSaga(DeviceRepository deviceRepository,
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

    /** 本 Saga 支持的任务类型。 */
    protected abstract TaskType supportedType();

    /** 执行阶段（刻录/扫描/回迁），由子类实现并发布对应 *Completed 事件。 */
    protected abstract void executeOnDrive(SagaState state);

    /** 启动流程（由 TaskDispatcher 调用）：设置初始状态并推进到第一步。 */
    public void start(SagaState state) {
        stateStore.put(state);
        state.setStep(TransferStep.PREPARE);
        state.setDeviceId(DEMO_DEVICE);
        state.setRobotId(DEMO_ROBOT);
        acquireLock(state);
    }

    // ── 步骤推进 ──────────────────────────────────────────────

    @Subscribe
    @Override
    public void on(DiscAndDriveAssignedEvent event) {
        // 由 start() 直接进入 acquireLock，无重复动作；保留订阅以完整表达事件流
    }

    private void acquireLock(SagaState s) {
        Device device = deviceRepository.load(s.getDeviceId());
        device.acquireLock(s.getTaskId());
        save(device);
        s.setStep(TransferStep.BIND);
    }

    @Subscribe
    public void on(DeviceLockAcquiredEvent e) {
        SagaState s = state(e.taskId());
        if (s == null) return;
        Disc disc = discRepository.getById(s.getDiscId());
        s.setSourceLocation(disc.getCurrentLocation());
        s.setHomeLocation(disc.getHomeLocation());
        if (!disc.bind(s.getTaskId())) {
            save(disc); // DiscBindingFailed → CompensationPolicy 扫尾
            return;
        }
        save(disc);
        s.setStep(TransferStep.RESERVE);
    }

    @Subscribe
    public void on(DiscBoundEvent e) {
        SagaState s = state(e.taskId());
        if (s == null) return;
        Drive drive = driveRepository.getById(s.getDriveId());
        if (!drive.reserve(s.getTaskId())) {
            save(drive); // DriveReservationFailed → CompensationPolicy 扫尾
            return;
        }
        save(drive);
        s.setStep(TransferStep.ROTATE_SRC);
    }

    @Subscribe
    public void on(DriveReservedEvent e) {
        SagaState s = state(e.taskId());
        if (s == null) return;
        rotateDrumTo(s.getTaskId(), s.getSourceLocation().column());
        s.setStep(TransferStep.OPEN_SRC);
    }

    @Subscribe
    public void on(org.dxy.domain.event.device.DrumRotatedEvent e) {
        SagaState s = state(e.taskId());
        if (s == null) return;
        DiscPosition pos = s.getStep() == TransferStep.OPEN_HOME ? s.getHomeLocation() : s.getSourceLocation();
        TransferStep next = s.getStep() == TransferStep.OPEN_HOME ? TransferStep.OPEN_HOME : TransferStep.OPEN_SRC;
        Magazine magazine = magazine(pos);
        magazine.open(s.getTaskId());
        save(magazine);
        s.setStep(next);
    }

    @Subscribe
    public void on(MagazineOpenedEvent e) {
        SagaState s = state(e.taskId());
        if (s == null) return;
        if (s.getStep() == TransferStep.OPEN_SRC) {
            RobotArm robot = robot();
            robot.pickDisc(s.getTaskId(), s.getDiscId(), s.getSourceLocation());
            save(robot);
            s.setStep(TransferStep.PICK_SRC);
        } else if (s.getStep() == TransferStep.OPEN_HOME) {
            MotionTarget motion = deviceRepository.load(s.getDeviceId())
                    .motionTo(CarryTarget.toSlot(s.getDeviceId(), s.getHomeLocation()));
            deviceExecution.carryMove(s.getRobotId(), motion);
            RobotArm robot = robot();
            robot.carryMove(s.getDeviceId().value(), s.getTaskId(), s.getDiscId(), motion);
            robot.placeDisc(s.getTaskId(), s.getDiscId(), LocationType.SLOT, (long) s.getHomeLocation().discIndex());
            save(robot);
            s.setStep(TransferStep.PLACE_HOME);
        }
    }

    @Subscribe
    public void on(DiscPickedEvent e) {
        SagaState s = state(e.taskId());
        if (s == null) return;
        if (s.getStep() == TransferStep.PICK_SRC) {
            Magazine magazine = magazine(s.getSourceLocation());
            magazine.close(s.getTaskId());
            save(magazine);
            stateSyncPolicy.onDiscPicked(s.getTaskId(), s.getDiscId(), magazine, s.getSourceLocation().discIndex());
            s.setStep(TransferStep.CLOSE_SRC);
        } else if (s.getStep() == TransferStep.PICK_RETURN) {
            stateSyncPolicy.onDiscPickedFromDrive(s.getTaskId(), s.getDiscId(), s.getDriveId());
            Drive drive = driveRepository.getById(s.getDriveId());
            drive.retractTray(s.getTaskId());
            save(drive);
            s.setStep(TransferStep.RETRACT_RETURN);
        }
    }

    @Subscribe
    public void on(MagazineClosedEvent e) {
        SagaState s = state(e.taskId());
        if (s == null) return;
        if (s.getStep() == TransferStep.CLOSE_SRC) {
            MotionTarget motion = deviceRepository.load(s.getDeviceId())
                    .motionTo(CarryTarget.toDrive(s.getDeviceId(), s.getDriveId()));
            deviceExecution.carryMove(s.getRobotId(), motion);
            RobotArm robot = robot();
            robot.carryMove(s.getDeviceId().value(), s.getTaskId(), s.getDiscId(), motion);
            save(robot);
            s.setStep(TransferStep.CARRY_TO_DRIVE);
        } else if (s.getStep() == TransferStep.CLOSE_HOME) {
            RobotArm robot = robot();
            robot.finishReturn(s.getDeviceId().value(), s.getTaskId(), s.getDiscId(), s.getDriveId(), s.getHomeLocation());
            save(robot);
            s.setStep(TransferStep.DONE);
        }
    }

    @Subscribe
    public void on(DiscMovedEvent e) {
        SagaState s = state(e.taskId());
        if (s == null) return;
        if (s.getStep() == TransferStep.CARRY_TO_DRIVE) {
            Drive drive = driveRepository.getById(s.getDriveId());
            drive.ejectTray(s.getTaskId());
            save(drive);
            s.setStep(TransferStep.EJECT_LOAD);
        }
    }

    @Subscribe
    public void on(TrayEjectedEvent e) {
        SagaState s = state(e.taskId());
        if (s == null) return;
        if (s.getStep() == TransferStep.EJECT_LOAD) {
            RobotArm robot = robot();
            robot.placeDisc(s.getTaskId(), s.getDiscId(), LocationType.DRIVE, s.getDriveId().value());
            save(robot);
            s.setStep(TransferStep.PLACE_DRIVE);
        } else if (s.getStep() == TransferStep.EJECT_RETURN) {
            RobotArm robot = robot();
            robot.pickDisc(s.getTaskId(), s.getDiscId(), null);
            save(robot);
            s.setStep(TransferStep.PICK_RETURN);
        }
    }

    @Subscribe
    public void on(DiscPlacedEvent e) {
        SagaState s = state(e.taskId());
        if (s == null) return;
        if (s.getStep() == TransferStep.PLACE_DRIVE) {
            stateSyncPolicy.onDiscPlacedToDrive(s.getTaskId(), s.getDiscId(), s.getDriveId());
            Drive drive = driveRepository.getById(s.getDriveId());
            drive.retractTray(s.getTaskId());
            save(drive);
            s.setStep(TransferStep.RETRACT_LOAD);
        } else if (s.getStep() == TransferStep.PLACE_HOME) {
            stateSyncPolicy.onDiscPlacedToSlot(s.getTaskId(), s.getDiscId(), magazine(s.getHomeLocation()), s.getHomeLocation());
            Magazine magazine = magazine(s.getHomeLocation());
            magazine.close(s.getTaskId());
            save(magazine);
            s.setStep(TransferStep.CLOSE_HOME);
        }
    }

    @Subscribe
    public void on(TrayRetractedEvent e) {
        SagaState s = state(e.taskId());
        if (s == null) return;
        if (s.getStep() == TransferStep.RETRACT_LOAD) {
            s.setStep(TransferStep.EXECUTE);
            executeOnDrive(s);
        } else if (s.getStep() == TransferStep.RETRACT_RETURN) {
            rotateDrumTo(s.getTaskId(), s.getHomeLocation().column());
            s.setStep(TransferStep.OPEN_HOME);
        }
    }

    /** 转筒旋转：把目标列转到对准机械手的位置（Device 聚合内的转筒状态）。 */
    protected void rotateDrumTo(TaskId taskId, Integer column) {
        Device device = deviceRepository.load(DEMO_DEVICE);
        device.rotateDrum(taskId, column);
        save(device);
    }

    /** 执行完成后（BurnCompleted/ScanCompleted/MigrationCompleted）进入归还阶段。 */
    protected void startReturn(TaskId taskId) {
        SagaState s = state(taskId);
        if (s == null) return;
        RobotArm robot = robot();
        robot.startReturn(s.getDeviceId().value(), s.getTaskId(), s.getDiscId(), s.getDriveId(), s.getHomeLocation());
        save(robot);
        s.setStep(TransferStep.EJECT_RETURN);
    }

    @Subscribe
    public void on(ReturnStartedEvent e) {
        SagaState s = state(e.taskId());
        if (s == null) return;
        Drive drive = driveRepository.getById(s.getDriveId());
        drive.ejectTray(s.getTaskId());
        save(drive);
    }

    @Subscribe
    public void on(DiscReturnedEvent e) {
        SagaState s = state(e.taskId());
        if (s == null) return;
        taskRepository.getById(s.getTaskId()).ifPresent(task -> {
            task.complete("SUCCESS");
            taskRepository.update(task);
            flush(task);
        });
        // 正常闭环：主动释放执行权（补偿策略仅作失败/取消/兜底）
        releaseDeviceLock(s.getTaskId());
        stateStore.remove(s.getTaskId());
    }

    /** 正常路径主动释放设备执行权（幂等）；CompensationPolicy 仅在失败/取消/兜底时释放。 */
    protected void releaseDeviceLock(TaskId taskId) {
        Device device = deviceRepository.load(DEMO_DEVICE);
        if (device != null) {
            device.releaseLock(taskId);
            save(device);
        }
    }

    @Subscribe
    public void on(org.dxy.domain.event.exec.BurnCompletedEvent e) {
        startReturn(e.taskId());
    }

    @Subscribe
    public void on(org.dxy.domain.event.exec.ScanCompletedEvent e) {
        startReturn(e.taskId());
    }

    @Subscribe
    public void on(org.dxy.domain.event.exec.MigrationCompletedEvent e) {
        startReturn(e.taskId());
    }

    // ── 辅助 ──────────────────────────────────────────────────

    protected SagaState state(TaskId taskId) {
        SagaState s = stateStore.get(taskId);
        if (s == null || s.getTaskType() != supportedType()) {
            return null;
        }
        return s;
    }

    protected RobotArm robot() {
        return robotArmRepository.getById(DEMO_ROBOT);
    }

    protected Magazine magazine(DiscPosition pos) {
        return magazineRepository.findByCoordinate(pos.column(), pos.layer(), pos.slot());
    }

    protected void save(Aggregate aggregate) {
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

    protected void flush(Aggregate aggregate) {
        for (DomainEvent event : aggregate.pullEvents()) {
            eventBus.post(event);
        }
    }

    protected void fail(TaskId taskId, DriveId driveId, String code, String message) {
        log.error("[Saga] failure | taskId={}, code={}, message={}", taskId.value(), code, message);
        stateStore.remove(taskId);
        compensationPolicy.onFailure(taskId, driveId, code, message);
    }
}
