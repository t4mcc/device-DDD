package org.dxy.domain.model.saga;

import com.google.common.eventbus.EventBus;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.event.exec.BurnCompletedEvent;
import org.dxy.domain.event.exec.BurnFailedEvent;
import org.dxy.domain.event.exec.BurnStartedEvent;
import org.dxy.domain.event.exec.MigrationCompletedEvent;
import org.dxy.domain.event.exec.MigrationFailedEvent;
import org.dxy.domain.event.exec.MigrationStartedEvent;
import org.dxy.domain.event.exec.ScanCompletedEvent;
import org.dxy.domain.event.exec.ScanFailedEvent;
import org.dxy.domain.event.exec.ScanStartedEvent;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.aggregate.RobotArm;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.policy.CompensationPolicy;
import org.dxy.domain.model.policy.StateSyncPolicy;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.DeviceExecution;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.domain.port.repository.RobotArmRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.type.constant.LocationType;
import org.dxy.type.dto.DeviceResult;

/**
 * 取盘 → 装载 → 执行 → 归还 的通用编排基类（业务里程碑粒度）。
 * 硬件动作顺序在实现层展开（对应流程设计层状态图）。
 */
@Slf4j
public abstract class AbstractTransferSaga {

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

    protected static final DeviceId DEMO_DEVICE = DeviceId.builder().value(1L).build();
    protected static final RobotId DEMO_ROBOT = RobotId.builder().value(1L).build();

    protected AbstractTransferSaga(DeviceRepository deviceRepository,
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
        this.driveRepository = driveRepository;
        this.discRepository = discRepository;
        this.taskRepository = taskRepository;
        this.deviceExecution = deviceExecution;
        this.eventBus = eventBus;
        this.stateSyncPolicy = stateSyncPolicy;
        this.compensationPolicy = compensationPolicy;
    }

    protected void run(Task task) {
        TaskId taskId = task.getTaskId();
        DiscId discId = task.getDiscId();
        DriveId driveId = task.getDriveId();
        try {
            Device device = deviceRepository.load(DEMO_DEVICE);
            RobotArm robot = robotArmRepository.getById(DEMO_ROBOT);
            Disc disc = discRepository.getById(discId);
            Drive drive = driveRepository.getById(driveId);
            if (disc == null || drive == null || device == null || robot == null) {
                throw new IllegalStateException("资源不存在: disc=" + discId + ", drive=" + driveId);
            }

            // 1. 预备：执行权 + 绑定 + 预留
            device.acquireLock(taskId);
            publishAndSave(device);

            DiscPosition source = disc.getCurrentLocation();
            disc.bind(taskId);
            publishAndSave(disc);

            drive.reserve(taskId);
            publishAndSave(drive);

            // 2. 取盘装载
            Magazine sourceMagazine = magazineRepository.getById(MagazineId.builder().value((long) source.slot()).build());
            device.rotateDrum(taskId, source.column());
            publishAndSave(device);
            sourceMagazine.open(taskId);
            publishAndSave(sourceMagazine);

            robot.pickDisc(taskId, discId, source);
            publishAndSave(robot);
            sourceMagazine.close(taskId);
            publishAndSave(sourceMagazine);
            stateSyncPolicy.onDiscPicked(taskId, discId, sourceMagazine, source.discIndex());

            deviceExecution.carryMove(DEMO_ROBOT, driveZ(driveId));
            robot.carryMove(DEMO_DEVICE.value(), taskId, discId, driveZ(driveId));
            publishAndSave(robot);

            drive.ejectTray(taskId);
            publishAndSave(drive);
            robot.placeDisc(taskId, discId, LocationType.DRIVE, driveId.value());
            publishAndSave(robot);
            drive.retractTray(taskId);
            publishAndSave(drive);
            stateSyncPolicy.onDiscPlacedToDrive(taskId, discId, driveId);

            // 3. 执行
            executeOnDrive(taskId, discId, driveId);

            // 4. 归还到原位
            DiscPosition home = disc.getHomeLocation();
            robot.startReturn(DEMO_DEVICE.value(), taskId, discId, driveId, home);
            publishAndSave(robot);

            drive.ejectTray(taskId);
            publishAndSave(drive);
            robot.pickDisc(taskId, discId, home);
            publishAndSave(robot);
            drive.retractTray(taskId);
            publishAndSave(drive);
            stateSyncPolicy.onDiscPickedFromDrive(taskId, discId, driveId);

            device.rotateDrum(taskId, home.column());
            publishAndSave(device);
            Magazine homeMagazine = magazineRepository.getById(MagazineId.builder().value((long) home.slot()).build());
            homeMagazine.open(taskId);
            publishAndSave(homeMagazine);
            robot.carryMove(DEMO_DEVICE.value(), taskId, discId, home.layer() * 100);
            publishAndSave(robot);
            robot.placeDisc(taskId, discId, LocationType.SLOT, (long) home.discIndex());
            publishAndSave(robot);
            homeMagazine.close(taskId);
            publishAndSave(homeMagazine);

            robot.finishReturn(DEMO_DEVICE.value(), taskId, discId, driveId, home);
            publishAndSave(robot);
            stateSyncPolicy.onDiscReturned(taskId, discId, homeMagazine, home);

            // 5. 闭环
            task.complete("SUCCESS");
            publishAndSave(task);
            compensationPolicy.onTaskCompleted(taskId);
        } catch (Exception e) {
            log.error("[Saga] task failed | taskId={}", taskId.value(), e);
            compensationPolicy.onFailure(taskId, driveId, "SAGA_FAILED", e.getMessage());
        }
    }

    protected abstract void executeOnDrive(TaskId taskId, DiscId discId, DriveId driveId);

    protected void publishExecStarted(TaskId taskId, DiscId discId, DriveId driveId) {
        eventBus.post(BurnStartedEvent.builder().deviceId(DEMO_DEVICE.value()).taskId(taskId).discId(discId).driveId(driveId).build());
    }

    protected void publishExecCompleted(TaskId taskId, DiscId discId, String result) {
        eventBus.post(BurnCompletedEvent.builder().deviceId(DEMO_DEVICE.value()).taskId(taskId).discId(discId).result(result).build());
    }

    protected void publishExecFailed(TaskId taskId, DiscId discId, String errorCode, String reason) {
        eventBus.post(BurnFailedEvent.builder().deviceId(DEMO_DEVICE.value()).taskId(taskId).discId(discId).errorCode(errorCode).reason(reason).build());
    }

    protected void postScanStarted(TaskId taskId, DiscId discId, DriveId driveId) {
        eventBus.post(ScanStartedEvent.builder().deviceId(DEMO_DEVICE.value()).taskId(taskId).discId(discId).driveId(driveId).build());
    }

    protected void postScanCompleted(TaskId taskId, DiscId discId, String result) {
        eventBus.post(ScanCompletedEvent.builder().deviceId(DEMO_DEVICE.value()).taskId(taskId).discId(discId).result(result).build());
    }

    protected void postScanFailed(TaskId taskId, DiscId discId, String errorCode, String reason) {
        eventBus.post(ScanFailedEvent.builder().deviceId(DEMO_DEVICE.value()).taskId(taskId).discId(discId).errorCode(errorCode).reason(reason).build());
    }

    protected void postMigrationStarted(TaskId taskId, DiscId discId, DriveId driveId) {
        eventBus.post(MigrationStartedEvent.builder().deviceId(DEMO_DEVICE.value()).taskId(taskId).discId(discId).driveId(driveId).build());
    }

    protected void postMigrationCompleted(TaskId taskId, DiscId discId, String result) {
        eventBus.post(MigrationCompletedEvent.builder().deviceId(DEMO_DEVICE.value()).taskId(taskId).discId(discId).result(result).build());
    }

    protected void postMigrationFailed(TaskId taskId, DiscId discId, String errorCode, String reason) {
        eventBus.post(MigrationFailedEvent.builder().deviceId(DEMO_DEVICE.value()).taskId(taskId).discId(discId).errorCode(errorCode).reason(reason).build());
    }

    private int driveZ(DriveId driveId) {
        return driveId.value().intValue() * 100;
    }

    private void publishAndSave(Device device) {
        deviceRepository.save(device);
        flush(device);
    }

    private void publishAndSave(RobotArm robot) {
        robotArmRepository.save(robot);
        flush(robot);
    }

    private void publishAndSave(Magazine magazine) {
        magazineRepository.save(magazine);
        flush(magazine);
    }

    private void publishAndSave(Drive drive) {
        driveRepository.save(drive);
        flush(drive);
    }

    private void publishAndSave(Disc disc) {
        discRepository.save(disc);
        flush(disc);
    }

    private void publishAndSave(Task task) {
        taskRepository.update(task);
        flush(task);
    }

    private void flush(org.dxy.domain.model.aggregate.Aggregate aggregate) {
        for (DomainEvent event : aggregate.pullEvents()) {
            eventBus.post(event);
        }
    }

    protected DeviceResult ok() {
        return DeviceResult.ok();
    }
}
