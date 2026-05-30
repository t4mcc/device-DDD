package org.dxy.domain.model.aggregate;

import lombok.Getter;
import org.dxy.domain.command.burn.BurnFailedCommand;
import org.dxy.domain.command.burn.BurnStartedCommand;
import org.dxy.domain.command.burn.BurnSucceededCommand;
import org.dxy.domain.command.burn.CleanFailedCommand;
import org.dxy.domain.command.burn.CleanStartedCommand;
import org.dxy.domain.command.burn.CleanSucceededCommand;
import org.dxy.domain.command.burn.DiscMoveFailedCommand;
import org.dxy.domain.command.burn.DiscMoveStartedCommand;
import org.dxy.domain.command.burn.DiscMoveSucceededCommand;
import org.dxy.domain.command.burn.DiscReturnFailedCommand;
import org.dxy.domain.command.burn.DiscReturnStartedCommand;
import org.dxy.domain.command.burn.DiscReturnSucceededCommand;
import org.dxy.domain.command.burn.MigrateFailedCommand;
import org.dxy.domain.command.burn.MigrateStartedCommand;
import org.dxy.domain.command.burn.MigrateSucceededCommand;
import org.dxy.domain.command.burn.ResourcesAllocatedCommand;
import org.dxy.domain.command.burn.TaskCreatedCommand;
import org.dxy.domain.event.burn.BurnFailedEvent;
import org.dxy.domain.event.burn.BurnStartedEvent;
import org.dxy.domain.event.burn.BurnSucceededEvent;
import org.dxy.domain.event.burn.CleanFailedEvent;
import org.dxy.domain.event.burn.CleanStartedEvent;
import org.dxy.domain.event.burn.CleanSucceededEvent;
import org.dxy.domain.event.burn.DiscMoveFailedEvent;
import org.dxy.domain.event.burn.DiscMoveStartedEvent;
import org.dxy.domain.event.burn.DiscMoveSucceededEvent;
import org.dxy.domain.event.burn.DiscReturnFailedEvent;
import org.dxy.domain.event.burn.DiscReturnStartedEvent;
import org.dxy.domain.event.burn.DiscReturnSucceededEvent;
import org.dxy.domain.event.burn.MigrateFailedEvent;
import org.dxy.domain.event.burn.MigrateStartedEvent;
import org.dxy.domain.event.burn.MigrateSucceededEvent;
import org.dxy.domain.event.burn.ResourcesAllocatedEvent;
import org.dxy.domain.event.burn.TaskCreatedEvent;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.constant.StepStatus;
import org.dxy.type.constant.TaskStatus;
import org.dxy.type.constant.TaskStep;
import org.dxy.type.constant.TaskType;

@Getter
public class Task extends Aggregate {

    private TaskId taskId;
    private TaskType taskType;
    private TaskStep step;
    private StepStatus stepStatus;
    private TaskStatus status;

    private DeviceId deviceId;
    private DriveId driveId;
    private DiscId discId;

    private String errorCode;
    private String errorReason;

    public static Task create(TaskCreatedCommand command) {
        Task task = new Task();
        task.taskId = command.taskId();
        task.taskType = command.taskType();
        task.step = TaskStep.INIT;
        task.stepStatus = StepStatus.SUCCESS;
        task.status = TaskStatus.INIT;
        task.addEvent(TaskCreatedEvent.builder()
                .taskId(task.taskId)
                .taskType(task.taskType)
                .build());
        return task;
    }

    public void assignResources(DiscId discId, DriveId driveId) {
        if (discId == null) {
            throw new IllegalArgumentException("discId cannot be null");
        }
        if (driveId == null) {
            throw new IllegalArgumentException("driveId cannot be null");
        }
        this.discId = discId;
        this.driveId = driveId;
    }

    public void completeDeviceConfig(DeviceId deviceId) {
        if (this.taskType != TaskType.DEVICE_CONFIG) {
            throw new IllegalStateException("Only DEVICE_CONFIG task can complete device config");
        }
        validateNotTerminated();
        if (deviceId == null) {
            throw new IllegalArgumentException("deviceId cannot be null");
        }
        this.deviceId = deviceId;
        this.step = TaskStep.DEVICE_CONFIG;
        this.stepStatus = StepStatus.SUCCESS;
        this.status = TaskStatus.COMPLETED;
    }

    public void failDeviceConfig(String errorCode, String errorReason) {
        if (this.taskType != TaskType.DEVICE_CONFIG) {
            throw new IllegalStateException("Only DEVICE_CONFIG task can fail device config");
        }
        this.step = TaskStep.DEVICE_CONFIG;
        markCurrentStepFailed(errorCode, errorReason);
    }

    public void handle(ResourcesAllocatedCommand cmd) {
        ensureStep(TaskStep.INIT);
        this.discId = cmd.discId();
        this.driveId = cmd.driveId();
        advanceTo(TaskStep.RESOURCES_ALLOCATED, TaskStatus.READY);
        addEvent(ResourcesAllocatedEvent.builder()
                .taskId(taskId)
                .discId(discId)
                .driveId(driveId)
                .taskType(taskType)
                .build());
    }

    public void handle(DiscMoveStartedCommand cmd) {
        ensureStep(TaskStep.RESOURCES_ALLOCATED);
        advanceTo(TaskStep.MOVE_IN, TaskStatus.RUNNING);
        addEvent(DiscMoveStartedEvent.builder()
                .taskId(taskId)
                .discId(discId)
                .driveId(driveId)
                .build());
    }

    public void handle(DiscMoveSucceededCommand cmd) {
        ensureStep(TaskStep.MOVE_IN);
        completeCurrentStep();
        addEvent(DiscMoveSucceededEvent.builder()
                .taskId(taskId)
                .discId(discId)
                .driveId(driveId)
                .taskType(taskType)
                .build());
    }

    public void handle(DiscMoveFailedCommand cmd) {
        ensureStep(TaskStep.MOVE_IN);
        markCurrentStepFailed(cmd.errorCode(), cmd.errorReason());
        addEvent(DiscMoveFailedEvent.builder()
                .taskId(taskId)
                .discId(discId)
                .driveId(driveId)
                .errorCode(cmd.errorCode())
                .errorReason(cmd.errorReason())
                .build());
    }

    public void handle(BurnStartedCommand cmd) {
        ensureStep(TaskStep.MOVE_IN);
        advanceTo(TaskStep.BURN, TaskStatus.RUNNING);
        addEvent(BurnStartedEvent.builder()
                .taskId(taskId)
                .discId(discId)
                .driveId(driveId)
                .taskType(taskType)
                .build());
    }

    public void handle(BurnSucceededCommand cmd) {
        ensureStep(TaskStep.BURN);
        completeCurrentStep();
        addEvent(BurnSucceededEvent.builder()
                .taskId(taskId)
                .discId(discId)
                .driveId(driveId)
                .taskType(taskType)
                .build());
    }

    public void handle(BurnFailedCommand cmd) {
        ensureStep(TaskStep.BURN);
        markCurrentStepFailed(cmd.errorCode(), cmd.errorReason());
        addEvent(BurnFailedEvent.builder()
                .taskId(taskId)
                .discId(discId)
                .driveId(driveId)
                .taskType(taskType)
                .errorCode(cmd.errorCode())
                .errorReason(cmd.errorReason())
                .build());
    }

    public void handle(MigrateStartedCommand cmd) {
        ensureStep(TaskStep.BURN);
        advanceTo(TaskStep.MIGRATE, TaskStatus.RUNNING);
        addEvent(MigrateStartedEvent.builder()
                .taskId(taskId)
                .discId(discId)
                .driveId(driveId)
                .taskType(taskType)
                .build());
    }

    public void handle(MigrateSucceededCommand cmd) {
        ensureStep(TaskStep.MIGRATE);
        completeCurrentStep();
        addEvent(MigrateSucceededEvent.builder()
                .taskId(taskId)
                .discId(discId)
                .driveId(driveId)
                .taskType(taskType)
                .build());
    }

    public void handle(MigrateFailedCommand cmd) {
        ensureStep(TaskStep.MIGRATE);
        markCurrentStepFailed(cmd.errorCode(), cmd.errorReason());
        addEvent(MigrateFailedEvent.builder()
                .taskId(taskId)
                .discId(discId)
                .driveId(driveId)
                .taskType(taskType)
                .errorCode(cmd.errorCode())
                .errorReason(cmd.errorReason())
                .build());
    }

    public void handle(CleanStartedCommand cmd) {
        ensureStep(TaskStep.RESOURCES_ALLOCATED);
        advanceTo(TaskStep.CLEAN, TaskStatus.RUNNING);
        addEvent(CleanStartedEvent.builder()
                .taskId(taskId)
                .discId(discId)
                .driveId(driveId)
                .taskType(taskType)
                .build());
    }

    public void handle(CleanSucceededCommand cmd) {
        ensureStep(TaskStep.CLEAN);
        completeCurrentStep();
        this.status = TaskStatus.COMPLETED;
        addEvent(CleanSucceededEvent.builder()
                .taskId(taskId)
                .discId(discId)
                .driveId(driveId)
                .taskType(taskType)
                .build());
    }

    public void handle(CleanFailedCommand cmd) {
        ensureStep(TaskStep.CLEAN);
        markCurrentStepFailed(cmd.errorCode(), cmd.errorReason());
        addEvent(CleanFailedEvent.builder()
                .taskId(taskId)
                .discId(discId)
                .driveId(driveId)
                .taskType(taskType)
                .errorCode(cmd.errorCode())
                .errorReason(cmd.errorReason())
                .build());
    }

    public void handle(DiscReturnStartedCommand cmd) {
        ensureOneOf(TaskStep.BURN, TaskStep.MIGRATE);
        advanceTo(TaskStep.MOVE_OUT, TaskStatus.RUNNING);
        addEvent(DiscReturnStartedEvent.builder()
                .taskId(taskId)
                .discId(discId)
                .driveId(driveId)
                .taskType(taskType)
                .build());
    }

    public void handle(DiscReturnSucceededCommand cmd) {
        ensureStep(TaskStep.MOVE_OUT);
        completeCurrentStep();
        this.status = TaskStatus.COMPLETED;
        addEvent(DiscReturnSucceededEvent.builder()
                .taskId(taskId)
                .discId(discId)
                .driveId(driveId)
                .taskType(taskType)
                .build());
    }

    public void handle(DiscReturnFailedCommand cmd) {
        ensureStep(TaskStep.MOVE_OUT);
        markCurrentStepFailed(cmd.errorCode(), cmd.errorReason());
        addEvent(DiscReturnFailedEvent.builder()
                .taskId(taskId)
                .discId(discId)
                .driveId(driveId)
                .taskType(taskType)
                .errorCode(cmd.errorCode())
                .errorReason(cmd.errorReason())
                .build());
    }

    public static Task load(TaskId taskId, TaskType taskType, TaskStatus status, String errorCode, String errorReason) {
        Task task = new Task();
        task.taskId = taskId;
        task.taskType = taskType;
        task.step = TaskStep.INIT;
        task.stepStatus = org.dxy.type.constant.StepStatus.SUCCESS;
        task.status = status;
        task.errorCode = errorCode;
        task.errorReason = errorReason;
        return task;
    }

    private void advanceTo(TaskStep nextStep, TaskStatus newStatus) {
        this.step = nextStep;
        this.stepStatus = StepStatus.RUNNING;
        this.status = newStatus;
    }

    private void completeCurrentStep() {
        this.stepStatus = StepStatus.SUCCESS;
    }

    private void markCurrentStepFailed(String errorCode, String errorReason) {
        this.stepStatus = StepStatus.FAILED;
        this.status = TaskStatus.FAILED;
        this.errorCode = errorCode;
        this.errorReason = errorReason;
    }

    private void ensureStep(TaskStep expected) {
        if (this.step != expected) {
            throw new IllegalStateException("Illegal task step: current=" + step + ", expected=" + expected);
        }
    }

    private void ensureOneOf(TaskStep... expected) {
        for (TaskStep step : expected) {
            if (this.step == step) {
                return;
            }
        }
        throw new IllegalStateException("Illegal task step: current=" + step);
    }

    private void validateNotTerminated() {
        if (this.status == TaskStatus.COMPLETED || this.status == TaskStatus.FAILED) {
            throw new IllegalStateException("Task already terminated: " + this.status);
        }
    }
}
