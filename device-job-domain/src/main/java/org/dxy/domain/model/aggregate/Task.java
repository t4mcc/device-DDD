package org.dxy.domain.model.aggregate;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.dxy.domain.event.task.DiscAndDriveAssignedEvent;
import org.dxy.domain.event.task.DiscAndDriveFoundEvent;
import org.dxy.domain.event.task.TaskCancelledEvent;
import org.dxy.domain.event.task.TaskCompletedEvent;
import org.dxy.domain.event.task.TaskFailedEvent;
import org.dxy.domain.event.task.TaskStartedEvent;
import org.dxy.domain.exception.DomainException;
import org.dxy.domain.model.aggregate.spec.DiscDriveSpec;
import org.dxy.domain.model.aggregate.spec.TaskSpec;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.TaskStatus;
import org.dxy.domain.model.vo.TaskType;

/**
 * 任务单聚合。
 * <p>只保留所有任务共用的字段，任务类型与类型专属资源由 {@link TaskSpec} 表达。
 * 任务创建统一由 {@link TaskFactory} 负责。</p>
 */
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Task extends Aggregate {

    /** 任务ID */
    private TaskId taskId;
    /** 任务类型与类型专属资源 */
    private TaskSpec spec;
    /** 执行任务的设备 */
    private DeviceId deviceId;
    /** 任务状态：待调度/执行中/成功/失败/已取消 */
    private TaskStatus status;
    /** 失败错误码 */
    private String errorCode;
    /** 失败原因 */
    private String errorReason;
    /** 创建请求幂等键，可为空 */
    private String requestId;

    /** 返回任务类型；类型由 spec 提供。 */
    public TaskType getTaskType() {
        return spec != null ? spec.type() : null;
    }

    /** 调度器接收任务后进入执行中；重复调度保持幂等。 */
    public void start() {
        if (status != TaskStatus.PENDING) {
            return;
        }
        this.status = TaskStatus.RUNNING;
        addEvent(TaskStartedEvent.builder()
                .taskId(taskId)
                .taskType(getTaskType())
                .build());
    }

    /** 指定任务执行的设备。 */
    public void assignExecutor(DeviceId deviceId) {
        this.deviceId = deviceId;
    }

    /** 绑定创建请求的幂等键。 */
    public void assignRequestId(String requestId) {
        this.requestId = requestId;
    }

    /** 资源分配：为需要光盘/光驱的任务替换 spec。 */
    public void assignDiscAndDrive(DiscId discId, DriveId driveId) {
        if (!(spec instanceof DiscDriveSpec discDriveSpec)) {
            return;
        }
        DiscDriveSpec assigned = discDriveSpec.assign(discId, driveId);
        this.spec = assigned;
        addEvent(DiscAndDriveAssignedEvent.builder()
                .taskId(taskId).taskType(getTaskType())
                .discId(assigned.discId()).driveId(assigned.driveId()).build());
    }

    /** 资源发现：任务自动发现光盘/光驱后替换 spec。 */
    public void foundDiscAndDrive(DiscId discId, DriveId driveId) {
        if (!(spec instanceof DiscDriveSpec discDriveSpec)) {
            return;
        }
        DiscDriveSpec assigned = discDriveSpec.assign(discId, driveId);
        this.spec = assigned;
        addEvent(DiscAndDriveFoundEvent.builder()
                .taskId(taskId).taskType(getTaskType())
                .discId(assigned.discId()).driveId(assigned.driveId()).build());
    }

    /** 是否已进入终态（成功/失败/取消）。 */
    public boolean isTerminal() {
        return status == TaskStatus.SUCCESS
                || status == TaskStatus.FAILED
                || status == TaskStatus.CANCELLED;
    }

    /** 任务成功完成；待调度任务会先进入执行中。 */
    public void complete(String result) {
        if (status == TaskStatus.PENDING) {
            start();
        }
        this.status = TaskStatus.SUCCESS;
        addEvent(TaskCompletedEvent.builder()
                .taskId(taskId).taskType(getTaskType()).result(result).build());
    }

    /** 任务失败；待调度任务会先进入执行中。 */
    public void fail(String errorCode, String errorReason) {
        if (status == TaskStatus.PENDING) {
            start();
        }
        this.status = TaskStatus.FAILED;
        this.errorCode = errorCode;
        this.errorReason = errorReason;
        addEvent(TaskFailedEvent.builder()
                .taskId(taskId).taskType(getTaskType())
                .errorCode(errorCode).errorReason(errorReason).build());
    }

    /** 取消任务；成功或已取消的任务不允许再次取消。 */
    public void cancel(String reason) {
        if (status == TaskStatus.SUCCESS || status == TaskStatus.CANCELLED) {
            throw new DomainException("Cannot cancel task at status: " + status);
        }
        this.status = TaskStatus.CANCELLED;
        addEvent(TaskCancelledEvent.builder()
                .taskId(taskId).reason(reason).build());
    }
}
