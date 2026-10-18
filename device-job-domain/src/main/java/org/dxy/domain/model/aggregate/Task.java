package org.dxy.domain.model.aggregate;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.dxy.domain.event.task.BurnTaskCreatedEvent;
import org.dxy.domain.event.task.DiscAndDriveAssignedEvent;
import org.dxy.domain.event.task.DiscAndDriveFoundEvent;
import org.dxy.domain.event.task.MigrateTaskCreatedEvent;
import org.dxy.domain.event.task.MoveTaskCreatedEvent;
import org.dxy.domain.event.task.ScanTaskCreatedEvent;
import org.dxy.domain.event.task.TaskCancelledEvent;
import org.dxy.domain.event.task.TaskCompletedEvent;
import org.dxy.domain.event.task.TaskFailedEvent;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.TaskStatus;
import org.dxy.type.constant.TaskType;

/**
 * 任务单聚合（VIP 字段：discId + driveId + targetLocation(仅移动) + status）。
 * 源槽位 / 归还原位均由 discId 从 Disc 台账解析，不冗余存储。
 */
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Task extends Aggregate {

    private TaskId taskId;
    private TaskType taskType;
    private DiscId discId;
    private DriveId driveId;
    private DiscPosition targetLocation;
    /** 执行设备（创建任务时由应用层写入，Saga 不再写死 demo id） */
    private DeviceId deviceId;
    /** 执行机械手 */
    private RobotId robotId;
    private TaskStatus status;
    private String errorCode;
    private String errorReason;

    public static Task createBurn(TaskId taskId, String businessSource, DriveId targetDriveId) {
        Task task = base(taskId, TaskType.BURN, targetDriveId, null);
        task.addEvent(BurnTaskCreatedEvent.builder()
                .taskId(taskId).businessSource(businessSource).targetDriveId(targetDriveId).build());
        return task;
    }

    public static Task createScan(TaskId taskId, String businessSource, DriveId targetDriveId) {
        Task task = base(taskId, TaskType.SCAN, targetDriveId, null);
        task.addEvent(ScanTaskCreatedEvent.builder()
                .taskId(taskId).businessSource(businessSource).targetDriveId(targetDriveId).build());
        return task;
    }

    public static Task createMigrate(TaskId taskId, String businessSource, DriveId targetDriveId) {
        Task task = base(taskId, TaskType.MIGRATE, targetDriveId, null);
        task.addEvent(MigrateTaskCreatedEvent.builder()
                .taskId(taskId).businessSource(businessSource).targetDriveId(targetDriveId).build());
        return task;
    }

    public static Task createMove(TaskId taskId, String businessSource, DiscPosition sourceLocation, DiscPosition targetLocation) {
        Task task = base(taskId, TaskType.MOVE, null, targetLocation);
        task.addEvent(MoveTaskCreatedEvent.builder()
                .taskId(taskId).businessSource(businessSource)
                .sourceLocation(sourceLocation).targetLocation(targetLocation).build());
        return task;
    }

    private static Task base(TaskId taskId, TaskType taskType, DriveId driveId, DiscPosition targetLocation) {
        return Task.builder()
                .taskId(taskId)
                .taskType(taskType)
                .driveId(driveId)
                .targetLocation(targetLocation)
                .status(TaskStatus.RUNNING)
                .build();
    }

    /** 指定任务执行的设备与机械手（应用层在创建任务时写入）。 */
    public void assignExecutor(DeviceId deviceId, RobotId robotId) {
        this.deviceId = deviceId;
        this.robotId = robotId;
    }

    public void assignDiscAndDrive(DiscId discId, DriveId driveId) {
        this.discId = discId;
        if (driveId != null) {
            this.driveId = driveId;
        }
        addEvent(DiscAndDriveAssignedEvent.builder()
                .taskId(taskId).taskType(taskType).discId(discId).driveId(driveId).build());
    }

    public void foundDiscAndDrive(DiscId discId, DriveId driveId) {
        this.discId = discId;
        if (driveId != null) {
            this.driveId = driveId;
        }
        addEvent(DiscAndDriveFoundEvent.builder()
                .taskId(taskId).taskType(taskType).discId(discId).driveId(driveId).build());
    }

    public void complete(String result) {
        this.status = TaskStatus.SUCCESS;
        addEvent(TaskCompletedEvent.builder()
                .taskId(taskId).taskType(taskType).result(result).build());
    }

    public void fail(String errorCode, String errorReason) {
        this.status = TaskStatus.FAILED;
        this.errorCode = errorCode;
        this.errorReason = errorReason;
        addEvent(TaskFailedEvent.builder()
                .taskId(taskId).taskType(taskType)
                .errorCode(errorCode).errorReason(errorReason).build());
    }

    public void cancel(String reason) {
        if (status == TaskStatus.SUCCESS || status == TaskStatus.CANCELLED) {
            throw new IllegalStateException("Cannot cancel task at status: " + status);
        }
        this.status = TaskStatus.CANCELLED;
        addEvent(TaskCancelledEvent.builder()
                .taskId(taskId).reason(reason).build());
    }
}
