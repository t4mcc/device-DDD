package org.dxy.domain.model.aggregate;

import lombok.Getter;
import org.dxy.domain.command.burn.TaskCreatedCommand;
import org.dxy.domain.command.task.CompleteDeviceConfigCommand;
import org.dxy.domain.command.task.FailDeviceConfigCommand;
import org.dxy.domain.command.task.TaskCancelledCommand;
import org.dxy.domain.command.task.TaskCompletedCommand;
import org.dxy.domain.command.task.TaskFailedCommand;
import org.dxy.domain.command.task.TaskPausedCommand;
import org.dxy.domain.command.task.TaskResumedCommand;
import org.dxy.domain.command.task.TaskStartedCommand;
import org.dxy.domain.event.burn.TaskCreatedEvent;
import org.dxy.domain.event.task.TaskCancelledEvent;
import org.dxy.domain.event.task.TaskCompletedEvent;
import org.dxy.domain.event.task.TaskFailedEvent;
import org.dxy.domain.event.task.TaskPausedEvent;
import org.dxy.domain.event.task.TaskResumedEvent;
import org.dxy.domain.event.task.TaskStartedEvent;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.TaskStatus;
import org.dxy.type.constant.TaskType;

@Getter
public class Task extends Aggregate {

    private TaskId taskId;
    private TaskType taskType;
    private TaskStatus status;

    private DeviceId deviceId;

    private String errorCode;
    private String errorReason;

    public static Task create(TaskCreatedCommand command) {
        Task task = new Task();
        task.taskId = command.taskId();
        task.taskType = command.taskType();
        task.status = TaskStatus.NEW;
        task.addEvent(TaskCreatedEvent.builder()
                .taskId(task.taskId)
                .taskType(task.taskType)
                .build());
        return task;
    }

    public void handle(CompleteDeviceConfigCommand cmd) {
        if (this.taskType != TaskType.DEVICE_CONFIG) {
            throw new IllegalStateException("Only DEVICE_CONFIG task can complete device config");
        }
        validateNotTerminated();
        if (cmd.deviceId() == null) {
            throw new IllegalArgumentException("deviceId cannot be null");
        }
        this.deviceId = cmd.deviceId();
        this.status = TaskStatus.SUCCESS;
    }

    public void handle(FailDeviceConfigCommand cmd) {
        if (this.taskType != TaskType.DEVICE_CONFIG) {
            throw new IllegalStateException("Only DEVICE_CONFIG task can fail device config");
        }
        this.status = TaskStatus.FAILED;
        this.errorCode = cmd.errorCode();
        this.errorReason = cmd.errorReason();
    }

    public void handle(TaskStartedCommand cmd) {
        this.status = TaskStatus.RUNNING;
        addEvent(TaskStartedEvent.builder()
                .taskId(taskId)
                .taskType(taskType)
                .build());
    }

    public void handle(TaskCompletedCommand cmd) {
        validateNotTerminated();
        this.status = TaskStatus.SUCCESS;
        addEvent(TaskCompletedEvent.builder()
                .taskId(taskId)
                .taskType(taskType)
                .build());
    }

    public void handle(TaskFailedCommand cmd) {
        this.status = TaskStatus.FAILED;
        this.errorCode = cmd.errorCode();
        this.errorReason = cmd.errorReason();
        addEvent(TaskFailedEvent.builder()
                .taskId(taskId)
                .taskType(taskType)
                .errorCode(cmd.errorCode())
                .errorReason(cmd.errorReason())
                .build());
    }

    public void handle(TaskPausedCommand cmd) {
        this.status = TaskStatus.PAUSED;
        this.errorReason = cmd.reason();
        addEvent(TaskPausedEvent.builder()
                .taskId(taskId)
                .reason(cmd.reason())
                .build());
    }

    public void handle(TaskResumedCommand cmd) {
        this.status = TaskStatus.RUNNING;
        addEvent(TaskResumedEvent.builder()
                .taskId(taskId)
                .build());
    }

    public void handle(TaskCancelledCommand cmd) {
        this.status = TaskStatus.CANCELLED;
        this.errorReason = cmd.reason();
        addEvent(TaskCancelledEvent.builder()
                .taskId(taskId)
                .reason(cmd.reason())
                .build());
    }

    public static Task load(TaskId taskId, TaskType taskType, TaskStatus status,
                           DeviceId deviceId,
                           String errorCode, String errorReason) {
        Task task = new Task();
        task.taskId = taskId;
        task.taskType = taskType;
        task.status = status != null ? status : TaskStatus.NEW;
        task.deviceId = deviceId;
        task.errorCode = errorCode;
        task.errorReason = errorReason;
        return task;
    }

    private void validateNotTerminated() {
        if (this.status == TaskStatus.SUCCESS || this.status == TaskStatus.FAILED || this.status == TaskStatus.CANCELLED) {
            throw new IllegalStateException("Task already terminated: " + this.status);
        }
    }
}
