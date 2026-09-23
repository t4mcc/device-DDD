package org.dxy.domain.model.saga;

import com.google.common.eventbus.EventBus;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.aggregate.RobotArm;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.policy.CompensationPolicy;
import org.dxy.domain.model.policy.StateSyncPolicy;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DiscId;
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
import org.springframework.stereotype.Component;

/**
 * 单纯移动：场景C（库内移库）为默认演示路径。
 * 场景A（入光驱）/场景B（出光驱）由 MoveDisc 的源/目标元数据判定。
 */
@Slf4j
@Component
public class MoveSaga {

    private final DeviceRepository deviceRepository;
    private final RobotArmRepository robotArmRepository;
    private final MagazineRepository magazineRepository;
    private final DiscRepository discRepository;
    private final TaskRepository taskRepository;
    private final DeviceExecution deviceExecution;
    private final EventBus eventBus;
    private final StateSyncPolicy stateSyncPolicy;
    private final CompensationPolicy compensationPolicy;

    public MoveSaga(DeviceRepository deviceRepository,
                    RobotArmRepository robotArmRepository,
                    MagazineRepository magazineRepository,
                    DriveRepository driveRepository,
                    DiscRepository discRepository,
                    TaskRepository taskRepository,
                    DeviceExecution deviceExecution,
                    EventBus eventBus,
                    StateSyncPolicy stateSyncPolicy,
                    CompensationPolicy compensationPolicy) {
        this.deviceRepository = deviceRepository;
        this.robotArmRepository = robotArmRepository;
        this.magazineRepository = magazineRepository;
        this.discRepository = discRepository;
        this.taskRepository = taskRepository;
        this.deviceExecution = deviceExecution;
        this.eventBus = eventBus;
        this.stateSyncPolicy = stateSyncPolicy;
        this.compensationPolicy = compensationPolicy;
    }

    public void start(Task task) {
        TaskId taskId = task.getTaskId();
        DiscId discId = task.getDiscId();
        try {
            Device device = deviceRepository.load(AbstractTransferSaga.DEMO_DEVICE);
            RobotArm robot = robotArmRepository.getById(AbstractTransferSaga.DEMO_ROBOT);
            Disc disc = discRepository.getById(discId);
            DiscPosition from = disc.getCurrentLocation();
            DiscPosition to = task.getTargetLocation();

            device.acquireLock(taskId);
            flush(device);
            device.rotateDrum(taskId, from.column());
            flush(device);

            Magazine fromMag = magazineRepository.getById(MagazineId.builder().value((long) from.slot()).build());
            fromMag.open(taskId);
            flush(fromMag);
            robot.pickDisc(taskId, discId, from);
            flush(robot);
            fromMag.close(taskId);
            flush(fromMag);
            stateSyncPolicy.onDiscPicked(taskId, discId, fromMag, from.discIndex());

            deviceExecution.carryMove(AbstractTransferSaga.DEMO_ROBOT, to.layer() * 100);
            robot.carryMove(AbstractTransferSaga.DEMO_DEVICE.value(), taskId, discId, to.layer() * 100);
            flush(robot);

            device.rotateDrum(taskId, to.column());
            flush(device);
            Magazine toMag = magazineRepository.getById(MagazineId.builder().value((long) to.slot()).build());
            toMag.open(taskId);
            flush(toMag);
            robot.placeDisc(taskId, discId, LocationType.SLOT, (long) to.discIndex());
            flush(robot);
            toMag.close(taskId);
            flush(toMag);
            stateSyncPolicy.onDiscPlacedToSlot(taskId, discId, toMag, to);

            task.complete("MOVED");
            taskRepository.update(task);
            flush(task);
            compensationPolicy.onTaskCompleted(taskId);
        } catch (Exception e) {
            log.error("[MoveSaga] failed | taskId={}", taskId.value(), e);
            compensationPolicy.onFailure(taskId, null, "MOVE_FAILED", e.getMessage());
        }
    }

    private void flush(org.dxy.domain.model.aggregate.Aggregate aggregate) {
        for (DomainEvent event : aggregate.pullEvents()) {
            eventBus.post(event);
        }
    }
}
