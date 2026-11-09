package org.dxy.domain.model.aggregate;

import org.dxy.domain.event.task.BurnTaskCreatedEvent;
import org.dxy.domain.event.task.CleanTaskCreatedEvent;
import org.dxy.domain.event.task.ClearDriveFaultTaskCreatedEvent;
import org.dxy.domain.event.task.ClearRobotFaultTaskCreatedEvent;
import org.dxy.domain.event.task.CloseMagazineTaskCreatedEvent;
import org.dxy.domain.event.task.EjectTrayTaskCreatedEvent;
import org.dxy.domain.event.task.HomeDrumTaskCreatedEvent;
import org.dxy.domain.event.task.HomeRobotArmTaskCreatedEvent;
import org.dxy.domain.event.task.MigrateTaskCreatedEvent;
import org.dxy.domain.event.task.MoveRobotArmTaskCreatedEvent;
import org.dxy.domain.event.task.MoveTaskCreatedEvent;
import org.dxy.domain.event.task.OpenMagazineTaskCreatedEvent;
import org.dxy.domain.event.task.PickDiscTaskCreatedEvent;
import org.dxy.domain.event.task.PlaceDiscTaskCreatedEvent;
import org.dxy.domain.event.task.RetractTrayTaskCreatedEvent;
import org.dxy.domain.event.task.RotateDrumTaskCreatedEvent;
import org.dxy.domain.event.task.ScanTaskCreatedEvent;
import org.dxy.domain.model.aggregate.spec.BurnSpec;
import org.dxy.domain.model.aggregate.spec.CleanSpec;
import org.dxy.domain.model.aggregate.spec.ClearDriveFaultSpec;
import org.dxy.domain.model.aggregate.spec.ClearRobotFaultSpec;
import org.dxy.domain.model.aggregate.spec.CloseMagazineSpec;
import org.dxy.domain.model.aggregate.spec.EjectTraySpec;
import org.dxy.domain.model.aggregate.spec.HomeDrumSpec;
import org.dxy.domain.model.aggregate.spec.HomeRobotArmSpec;
import org.dxy.domain.model.aggregate.spec.MigrateSpec;
import org.dxy.domain.model.aggregate.spec.MoveRobotArmSpec;
import org.dxy.domain.model.aggregate.spec.MoveSpec;
import org.dxy.domain.model.aggregate.spec.OpenMagazineSpec;
import org.dxy.domain.model.aggregate.spec.PickDiscSpec;
import org.dxy.domain.model.aggregate.spec.PlaceDiscSpec;
import org.dxy.domain.model.aggregate.spec.RetractTraySpec;
import org.dxy.domain.model.aggregate.spec.RotateDrumSpec;
import org.dxy.domain.model.aggregate.spec.ScanSpec;
import org.dxy.domain.model.aggregate.spec.TaskSpec;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.MigrateReturnMode;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.FileId;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.TaskStatus;

import java.util.List;

/**
 * 任务工厂：每种任务类型一个创建方法。
 */
public final class TaskFactory {

    private TaskFactory() {
    }

    public static Task createBurn(TaskId taskId, DiscId discId, DriveId driveId) {
        return createBurn(taskId, discId, driveId, null);
    }

    public static Task createBurn(TaskId taskId, DiscId discId, DriveId driveId, LogicalDiscId logicalDiscId) {
        Task task = base(taskId, new BurnSpec(discId, driveId, logicalDiscId));
        task.addEvent(BurnTaskCreatedEvent.builder()
                .taskId(taskId).targetDriveId(driveId).logicalDiscId(logicalDiscId).build());
        return task;
    }

    public static Task createScan(TaskId taskId, DiscId discId, DriveId driveId) {
        Task task = base(taskId, new ScanSpec(discId, driveId));
        task.addEvent(ScanTaskCreatedEvent.builder()
                .taskId(taskId).targetDriveId(driveId).build());
        return task;
    }

    public static Task createMigrate(TaskId taskId, DiscId discId, DriveId driveId) {
        return createMigrate(taskId, discId, driveId, null, null);
    }

    public static Task createMigrate(TaskId taskId, DiscId discId, DriveId driveId, LogicalDiscId logicalDiscId) {
        return createMigrate(taskId, discId, driveId, logicalDiscId, null);
    }

    public static Task createMigrate(TaskId taskId, DiscId discId, DriveId driveId, LogicalDiscId logicalDiscId,
                                     MigrateReturnMode returnMode) {
        Task task = base(taskId, new MigrateSpec(discId, driveId, logicalDiscId, returnMode));
        task.addEvent(MigrateTaskCreatedEvent.builder()
                .taskId(taskId).targetDriveId(driveId).logicalDiscId(logicalDiscId).build());
        return task;
    }

    public static Task createClean(TaskId taskId, List<FileId> fileIds) {
        Task task = base(taskId, new CleanSpec(fileIds));
        task.addEvent(CleanTaskCreatedEvent.builder()
                .taskId(taskId).fileIds(fileIds).build());
        return task;
    }

    public static Task createMove(TaskId taskId, DiscId discId, DriveId driveId) {
        MoveSpec spec = new MoveSpec(discId, driveId);
        Task task = base(taskId, spec);
        task.addEvent(MoveTaskCreatedEvent.builder()
                .taskId(taskId).discId(discId).targetDriveId(driveId).build());
        return task;
    }

    public static Task createOpenMagazine(TaskId taskId, DeviceId deviceId, MagazineId magazineId) {
        Task task = base(taskId, new OpenMagazineSpec(magazineId));
        task.assignExecutor(deviceId);
        task.addEvent(OpenMagazineTaskCreatedEvent.builder()
                .taskId(taskId).deviceId(deviceId).magazineId(magazineId).build());
        return task;
    }

    public static Task createCloseMagazine(TaskId taskId, DeviceId deviceId, MagazineId magazineId) {
        Task task = base(taskId, new CloseMagazineSpec(magazineId));
        task.assignExecutor(deviceId);
        task.addEvent(CloseMagazineTaskCreatedEvent.builder()
                .taskId(taskId).deviceId(deviceId).magazineId(magazineId).build());
        return task;
    }

    public static Task createPickDisc(TaskId taskId, DeviceId deviceId, DiscId discId) {
        Task task = base(taskId, new PickDiscSpec(discId));
        task.assignExecutor(deviceId);
        task.addEvent(PickDiscTaskCreatedEvent.builder()
                .taskId(taskId).deviceId(deviceId).discId(discId).build());
        return task;
    }

    public static Task createPlaceDisc(TaskId taskId, DeviceId deviceId, DiscId discId,
                                       DriveId driveId, DiscPosition targetLocation) {
        Task task = base(taskId, new PlaceDiscSpec(discId, driveId, targetLocation));
        task.assignExecutor(deviceId);
        task.addEvent(PlaceDiscTaskCreatedEvent.builder()
                .taskId(taskId).deviceId(deviceId).discId(discId)
                .driveId(driveId).targetLocation(targetLocation).build());
        return task;
    }

    public static Task createEjectTray(TaskId taskId, DeviceId deviceId, DriveId driveId) {
        Task task = base(taskId, new EjectTraySpec(driveId));
        task.assignExecutor(deviceId);
        task.addEvent(EjectTrayTaskCreatedEvent.builder()
                .taskId(taskId).deviceId(deviceId).driveId(driveId).build());
        return task;
    }

    public static Task createRetractTray(TaskId taskId, DeviceId deviceId, DriveId driveId) {
        Task task = base(taskId, new RetractTraySpec(driveId));
        task.assignExecutor(deviceId);
        task.addEvent(RetractTrayTaskCreatedEvent.builder()
                .taskId(taskId).deviceId(deviceId).driveId(driveId).build());
        return task;
    }

    public static Task createRotateDrum(TaskId taskId, DeviceId deviceId, Integer targetColumn) {
        Task task = base(taskId, new RotateDrumSpec(targetColumn));
        task.assignExecutor(deviceId);
        task.addEvent(RotateDrumTaskCreatedEvent.builder()
                .taskId(taskId).deviceId(deviceId).targetColumn(targetColumn).build());
        return task;
    }

    public static Task createHomeDrum(TaskId taskId, DeviceId deviceId) {
        Task task = base(taskId, new HomeDrumSpec());
        task.assignExecutor(deviceId);
        task.addEvent(HomeDrumTaskCreatedEvent.builder()
                .taskId(taskId).deviceId(deviceId).build());
        return task;
    }

    public static Task createMoveRobotArm(TaskId taskId, DeviceId deviceId,
                                          Integer targetLayer, Integer targetSlot) {
        Task task = base(taskId, new MoveRobotArmSpec(targetLayer, targetSlot));
        task.assignExecutor(deviceId);
        task.addEvent(MoveRobotArmTaskCreatedEvent.builder()
                .taskId(taskId).deviceId(deviceId)
                .targetLayer(targetLayer).targetSlot(targetSlot).build());
        return task;
    }

    public static Task createHomeRobotArm(TaskId taskId, DeviceId deviceId) {
        Task task = base(taskId, new HomeRobotArmSpec());
        task.assignExecutor(deviceId);
        task.addEvent(HomeRobotArmTaskCreatedEvent.builder()
                .taskId(taskId).deviceId(deviceId).build());
        return task;
    }

    public static Task createClearRobotFault(TaskId taskId, DeviceId deviceId) {
        Task task = base(taskId, new ClearRobotFaultSpec());
        task.assignExecutor(deviceId);
        task.addEvent(ClearRobotFaultTaskCreatedEvent.builder()
                .taskId(taskId).deviceId(deviceId).build());
        return task;
    }

    public static Task createClearDriveFault(TaskId taskId, DeviceId deviceId, DriveId driveId) {
        Task task = base(taskId, new ClearDriveFaultSpec(driveId));
        task.assignExecutor(deviceId);
        task.addEvent(ClearDriveFaultTaskCreatedEvent.builder()
                .taskId(taskId).deviceId(deviceId).driveId(driveId).build());
        return task;
    }

    private static Task base(TaskId taskId, TaskSpec spec) {
        return Task.builder()
                .taskId(taskId)
                .spec(spec)
                .status(TaskStatus.PENDING)
                .build();
    }
}
