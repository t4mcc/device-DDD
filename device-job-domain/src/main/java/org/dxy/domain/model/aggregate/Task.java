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

    /** 任务ID */
    private TaskId taskId;
    /** 任务类型：刻录/扫描/回迁/移动 */
    private TaskType taskType;
    /** 关联光盘（资源分配后写入） */
    private DiscId discId;
    /** 目标光驱（可空） */
    private DriveId driveId;
    /** 目标槽位（仅移动任务） */
    private DiscPosition targetLocation;
    /** 执行设备（创建任务时由应用层写入，Saga 不再写死 demo id） */
    private DeviceId deviceId;
    /** 任务状态：执行中/成功/失败/已取消 */
    private TaskStatus status;
    /** 失败错误码 */
    private String errorCode;
    /** 失败原因 */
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

    public static Task createMove(TaskId taskId, String businessSource, DiscId discId, DriveId targetDriveId) {
        if (discId == null || targetDriveId == null) {
            throw new IllegalArgumentException("光盘ID与目标光驱ID不能为空");
        }
        Task task = base(taskId, TaskType.MOVE, targetDriveId, null);
        task.discId = discId;
        task.addEvent(MoveTaskCreatedEvent.builder()
                .taskId(taskId).businessSource(businessSource)
                .discId(discId).targetDriveId(targetDriveId).build());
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

    /** 指定任务执行的设备（应用层在创建任务时写入）。 */
    public void assignExecutor(DeviceId deviceId) {
        this.deviceId = deviceId;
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
