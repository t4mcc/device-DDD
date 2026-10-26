package org.dxy.domain.model.aggregate;

import org.dxy.domain.event.task.BurnTaskCreatedEvent;
import org.dxy.domain.event.task.DeviceActionTaskCreatedEvent;
import org.dxy.domain.event.task.MigrateTaskCreatedEvent;
import org.dxy.domain.event.task.MoveTaskCreatedEvent;
import org.dxy.domain.event.task.ScanTaskCreatedEvent;
import org.dxy.domain.model.aggregate.spec.BurnSpec;
import org.dxy.domain.model.aggregate.spec.CloseMagazineSpec;
import org.dxy.domain.model.aggregate.spec.EjectTraySpec;
import org.dxy.domain.model.aggregate.spec.MigrateSpec;
import org.dxy.domain.model.aggregate.spec.MoveSpec;
import org.dxy.domain.model.aggregate.spec.OpenMagazineSpec;
import org.dxy.domain.model.aggregate.spec.PickDiscSpec;
import org.dxy.domain.model.aggregate.spec.PlaceDiscSpec;
import org.dxy.domain.model.aggregate.spec.RetractTraySpec;
import org.dxy.domain.model.aggregate.spec.ScanSpec;
import org.dxy.domain.model.aggregate.spec.TaskSpec;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.TaskStatus;

/**
 * 任务工厂：每种任务类型一个创建方法。
 */
public final class TaskFactory {

    private TaskFactory() {
    }

    /** 创建刻录任务：光盘和目标光驱必须同时指定。 */
    public static Task createBurn(TaskId taskId, DiscId discId, DriveId driveId) {
        Task task = base(taskId, new BurnSpec(discId, driveId));
        task.addEvent(BurnTaskCreatedEvent.builder()
                .taskId(taskId).targetDriveId(driveId).build());
        return task;
    }

    /** 创建扫描任务：光盘和目标光驱必须同时指定。 */
    public static Task createScan(TaskId taskId, DiscId discId, DriveId driveId) {
        Task task = base(taskId, new ScanSpec(discId, driveId));
        task.addEvent(ScanTaskCreatedEvent.builder()
                .taskId(taskId).targetDriveId(driveId).build());
        return task;
    }

    /** 创建回迁任务：光盘和目标光驱必须同时指定。 */
    public static Task createMigrate(TaskId taskId, DiscId discId, DriveId driveId) {
        Task task = base(taskId, new MigrateSpec(discId, driveId));
        task.addEvent(MigrateTaskCreatedEvent.builder()
                .taskId(taskId).targetDriveId(driveId).build());
        return task;
    }

    /** 创建移盘任务：光盘和目标光驱必须同时指定。 */
    public static Task createMove(TaskId taskId, DiscId discId, DriveId driveId) {
        MoveSpec spec = new MoveSpec(discId, driveId);
        Task task = base(taskId, spec);
        task.addEvent(MoveTaskCreatedEvent.builder()
                .taskId(taskId)
                .discId(spec.discId()).targetDriveId(spec.driveId()).build());
        return task;
    }

    /** 创建拉开盘匣任务。 */
    public static Task createOpenMagazine(TaskId taskId, DeviceId deviceId, MagazineId magazineId) {
        OpenMagazineSpec spec = new OpenMagazineSpec(magazineId);
        Task task = base(taskId, spec);
        task.assignExecutor(deviceId);
        task.addEvent(DeviceActionTaskCreatedEvent.builder()
                .taskId(taskId)
                .taskType(spec.type())
                .deviceId(deviceId)
                .magazineId(magazineId)
                .build());
        return task;
    }

    /** 创建关闭盘匣任务。 */
    public static Task createCloseMagazine(TaskId taskId, DeviceId deviceId, MagazineId magazineId) {
        CloseMagazineSpec spec = new CloseMagazineSpec(magazineId);
        Task task = base(taskId, spec);
        task.assignExecutor(deviceId);
        task.addEvent(DeviceActionTaskCreatedEvent.builder()
                .taskId(taskId)
                .taskType(spec.type())
                .deviceId(deviceId)
                .magazineId(magazineId)
                .build());
        return task;
    }

    /** 创建机械手取盘任务。 */
    public static Task createPickDisc(TaskId taskId, DeviceId deviceId, DiscId discId) {
        PickDiscSpec spec = new PickDiscSpec(discId);
        Task task = base(taskId, spec);
        task.assignExecutor(deviceId);
        task.addEvent(DeviceActionTaskCreatedEvent.builder()
                .taskId(taskId)
                .taskType(spec.type())
                .deviceId(deviceId)
                .discId(discId)
                .build());
        return task;
    }

    /** 创建机械手放盘任务。 */
    public static Task createPlaceDisc(TaskId taskId, DeviceId deviceId, DiscId discId,
                                       DriveId driveId, DiscPosition targetLocation) {
        PlaceDiscSpec spec = new PlaceDiscSpec(discId, driveId, targetLocation);
        Task task = base(taskId, spec);
        task.assignExecutor(deviceId);
        task.addEvent(DeviceActionTaskCreatedEvent.builder()
                .taskId(taskId)
                .taskType(spec.type())
                .deviceId(deviceId)
                .discId(discId)
                .driveId(driveId)
                .targetLocation(targetLocation)
                .build());
        return task;
    }

    /** 创建弹出光驱抽片任务。 */
    public static Task createEjectTray(TaskId taskId, DeviceId deviceId, DriveId driveId) {
        EjectTraySpec spec = new EjectTraySpec(driveId);
        Task task = base(taskId, spec);
        task.assignExecutor(deviceId);
        task.addEvent(DeviceActionTaskCreatedEvent.builder()
                .taskId(taskId)
                .taskType(spec.type())
                .deviceId(deviceId)
                .driveId(driveId)
                .build());
        return task;
    }

    /** 创建收回光驱抽片任务。 */
    public static Task createRetractTray(TaskId taskId, DeviceId deviceId, DriveId driveId) {
        RetractTraySpec spec = new RetractTraySpec(driveId);
        Task task = base(taskId, spec);
        task.assignExecutor(deviceId);
        task.addEvent(DeviceActionTaskCreatedEvent.builder()
                .taskId(taskId)
                .taskType(spec.type())
                .deviceId(deviceId)
                .driveId(driveId)
                .build());
        return task;
    }

    /** 创建待调度任务。 */
    private static Task base(TaskId taskId, TaskSpec spec) {
        return Task.builder()
                .taskId(taskId)
                .spec(spec)
                .status(TaskStatus.PENDING)
                .build();
    }
}
