package org.dxy.cases.saga;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.listener.EventListener;
import org.dxy.cases.policy.CompensationPolicy;
import org.dxy.cases.policy.StateSyncPolicy;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.event.device.DeviceLockAcquiredEvent;
import org.dxy.domain.event.device.DeviceLockRejectedEvent;
import org.dxy.domain.event.device.DrumRotatedEvent;
import org.dxy.domain.event.disc.DiscBoundEvent;
import org.dxy.domain.event.magazine.MagazineClosedEvent;
import org.dxy.domain.event.magazine.MagazineOpenedEvent;
import org.dxy.domain.event.robot.DiscMovedEvent;
import org.dxy.domain.event.robot.DiscPickedEvent;
import org.dxy.domain.event.robot.DiscPlacedEvent;
import org.dxy.domain.event.task.DiscAndDriveAssignedEvent;
import org.dxy.domain.model.aggregate.Aggregate;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.aggregate.RobotArm;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.MagazineId;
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
import org.springframework.stereotype.Component;

/**
 * 单纯移动（场景C：库内移库）事件驱动编排。
 * state.sourceLocation=源槽位；state.homeLocation 复用为“目标槽位”。
 */
@Slf4j
@Component
public class MoveSaga implements EventListener<DiscAndDriveAssignedEvent> {

    private static final org.dxy.domain.model.vo.id.DeviceId DEMO_DEVICE =
            org.dxy.domain.model.vo.id.DeviceId.builder().value(1L).build();
    private static final org.dxy.domain.model.vo.id.RobotId DEMO_ROBOT =
            org.dxy.domain.model.vo.id.RobotId.builder().value(1L).build();

    private final DeviceRepository deviceRepository;
    private final RobotArmRepository robotArmRepository;
    private final MagazineRepository magazineRepository;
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
        org.dxy.domain.model.aggregate.Device device = deviceRepository.load(DEMO_DEVICE);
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
        if (!disc.bind(s.getTaskId())) {
            save(disc);
            return;
        }
        save(disc);
        s.setStep(TransferStep.BIND);
    }

    @Subscribe
    public void on(DiscBoundEvent e) {
        SagaState s = state(e.taskId());
        if (s == null) return;
        rotateDrumTo(s.getTaskId(), s.getSourceLocation().column());
        s.setStep(TransferStep.ROTATE_SRC);
    }

    private void rotateDrumTo(org.dxy.domain.model.vo.id.TaskId taskId, Integer column) {
        org.dxy.domain.model.aggregate.Device device = deviceRepository.load(DEMO_DEVICE);
        device.rotateDrum(taskId, column);
        save(device);
    }

    @Subscribe
    public void on(DrumRotatedEvent e) {
        SagaState s = state(e.taskId());
        if (s == null) return;
        DiscPosition pos = s.getStep() == TransferStep.OPEN_HOME ? s.getHomeLocation() : s.getSourceLocation();
        Magazine magazine = magazine(pos);
        magazine.open(s.getTaskId());
        save(magazine);
        s.setStep(s.getStep() == TransferStep.OPEN_HOME ? TransferStep.OPEN_HOME : TransferStep.OPEN_SRC);
    }

    @Subscribe
    public void on(MagazineOpenedEvent e) {
        SagaState s = state(e.taskId());
        if (s == null) return;
        RobotArm robot = robotArmRepository.getById(DEMO_ROBOT);
        if (s.getStep() == TransferStep.OPEN_SRC) {
            robot.pickDisc(s.getTaskId(), s.getDiscId(), s.getSourceLocation());
            save(robot);
            s.setStep(TransferStep.PICK_SRC);
        } else if (s.getStep() == TransferStep.OPEN_HOME) {
            deviceExecution.carryMove(s.getRobotId(), s.getHomeLocation().layer() * 100);
            robot.carryMove(s.getDeviceId().value(), s.getTaskId(), s.getDiscId(), s.getHomeLocation().layer() * 100);
            robot.placeDisc(s.getTaskId(), s.getDiscId(), LocationType.SLOT, (long) s.getHomeLocation().discIndex());
            save(robot);
            s.setStep(TransferStep.PLACE_HOME);
        }
    }

    @Subscribe
    public void on(DiscPickedEvent e) {
        SagaState s = state(e.taskId());
        if (s == null) return;
        Magazine magazine = magazine(s.getSourceLocation());
        magazine.close(s.getTaskId());
        save(magazine);
        stateSyncPolicy.onDiscPicked(s.getTaskId(), s.getDiscId(), magazine, s.getSourceLocation().discIndex());
        s.setStep(TransferStep.CLOSE_SRC);
    }

    @Subscribe
    public void on(MagazineClosedEvent e) {
        SagaState s = state(e.taskId());
        if (s == null) return;
        if (s.getStep() == TransferStep.CLOSE_SRC) {
            deviceExecution.carryMove(s.getRobotId(), s.getHomeLocation().layer() * 100);
            RobotArm robot = robotArmRepository.getById(DEMO_ROBOT);
            robot.carryMove(s.getDeviceId().value(), s.getTaskId(), s.getDiscId(), s.getHomeLocation().layer() * 100);
            save(robot);
            s.setStep(TransferStep.CARRY_HOME);
        } else if (s.getStep() == TransferStep.CLOSE_HOME) {
            taskRepository.getById(s.getTaskId()).ifPresent(task -> {
                task.complete("MOVED");
                taskRepository.update(task);
                flush(task);
            });
            releaseDeviceLock(s.getTaskId());
            stateStore.remove(s.getTaskId());
        }
    }

    /** 正常路径主动释放设备执行权（幂等）；补偿策略仅作兜底。 */
    private void releaseDeviceLock(org.dxy.domain.model.vo.id.TaskId taskId) {
        org.dxy.domain.model.aggregate.Device device = deviceRepository.load(DEMO_DEVICE);
        if (device != null) {
            device.releaseLock(taskId);
            save(device);
        }
    }

    @Subscribe
    public void on(DiscMovedEvent e) {
        SagaState s = state(e.taskId());
        if (s == null) return;
        rotateDrumTo(s.getTaskId(), s.getHomeLocation().column());
        s.setStep(TransferStep.OPEN_HOME);
    }

    @Subscribe
    public void on(DiscPlacedEvent e) {
        SagaState s = state(e.taskId());
        if (s == null) return;
        if (s.getStep() == TransferStep.PLACE_HOME) {
            stateSyncPolicy.onDiscPlacedToSlot(s.getTaskId(), s.getDiscId(), magazine(s.getHomeLocation()), s.getHomeLocation());
            Magazine magazine = magazine(s.getHomeLocation());
            magazine.close(s.getTaskId());
            save(magazine);
            s.setStep(TransferStep.CLOSE_HOME);
        }
    }

    private SagaState state(TaskId taskId) {
        SagaState s = stateStore.get(taskId);
        return (s != null && s.getTaskType() == TaskType.MOVE) ? s : null;
    }

    private Magazine magazine(DiscPosition pos) {
        return magazineRepository.getById(MagazineId.builder().value((long) pos.slot()).build());
    }

    private void save(Aggregate aggregate) {
        if (aggregate instanceof org.dxy.domain.model.aggregate.Device d) {
            deviceRepository.save(d);
        } else if (aggregate instanceof RobotArm r) {
            robotArmRepository.save(r);
        } else if (aggregate instanceof Magazine m) {
            magazineRepository.save(m);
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
