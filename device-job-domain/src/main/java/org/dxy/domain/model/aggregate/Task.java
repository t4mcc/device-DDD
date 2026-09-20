package org.dxy.domain.model.aggregate;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.dxy.domain.event.task.*;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.TaskState;
import org.dxy.type.constant.TaskStep;
import org.dxy.type.constant.TaskType;

@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Task extends Aggregate {

    private TaskId taskId;
    private TaskType taskType;
    private TaskState state;
    private TaskStep currentStep;
    private DiscId discId;
    private DriveId driveId;
    private DiscId sourceDiscId;
    private DriveId targetDriveId;
    private String errorCode;
    private String errorReason;
    private int retryCount;
    private int maxRetries;

    public static Task create(TaskId taskId, TaskType taskType, DiscId sourceDiscId, DriveId targetDriveId) {
        Task task = Task.builder()
                .taskId(taskId)
                .taskType(taskType)
                .state(TaskState.CREATED)
                .currentStep(TaskStep.INIT)
                .sourceDiscId(sourceDiscId)
                .targetDriveId(targetDriveId)
                .retryCount(0)
                .maxRetries(3)
                .build();
        task.addEvent(TaskCreatedEvent.builder()
                .taskId(taskId)
                .taskType(taskType)
                .sourceDiscId(sourceDiscId)
                .targetDriveId(targetDriveId)
                .build());
        return task;
    }

    public void allocateResources(DiscId discId, DriveId driveId) {
        if (this.state != TaskState.CREATED) {
            throw new IllegalStateException("Cannot allocate resources at state: " + this.state);
        }
        this.discId = discId;
        this.driveId = driveId;
        this.state = TaskState.PENDING;
        this.currentStep = TaskStep.ALLOCATING;
        addEvent(TaskResourcesAllocatedEvent.builder()
                .taskId(taskId)
                .discId(discId)
                .driveId(driveId)
                .build());
    }

    public void startExecution() {
        if (this.state != TaskState.PENDING) {
            throw new IllegalStateException("Cannot start execution at state: " + this.state);
        }
        this.state = TaskState.EXECUTING;
        this.currentStep = TaskStep.MOVING;
    }

    public void startBurn() {
        if (this.state != TaskState.EXECUTING) {
            throw new IllegalStateException("Cannot start burn at state: " + this.state);
        }
        this.currentStep = TaskStep.BURNING;
        addEvent(TaskBurnStartedEvent.builder()
                .taskId(taskId)
                .discId(discId)
                .driveId(driveId)
                .build());
    }

    public void startScan() {
        if (this.state != TaskState.EXECUTING) {
            throw new IllegalStateException("Cannot start scan at state: " + this.state);
        }
        this.currentStep = TaskStep.SCANNING;
        addEvent(TaskScanStartedEvent.builder()
                .taskId(taskId)
                .discId(discId)
                .driveId(driveId)
                .build());
    }

    public void startMigrate() {
        if (this.state != TaskState.EXECUTING) {
            throw new IllegalStateException("Cannot start migrate at state: " + this.state);
        }
        this.currentStep = TaskStep.MIGRATING;
        addEvent(TaskMigrateStartedEvent.builder()
                .taskId(taskId)
                .discId(discId)
                .driveId(driveId)
                .build());
    }

    public void startReturn() {
        if (this.state != TaskState.EXECUTING) {
            throw new IllegalStateException("Cannot start return at state: " + this.state);
        }
        this.currentStep = TaskStep.RETURNING;
    }

    public void complete() {
        if (this.state != TaskState.EXECUTING) {
            throw new IllegalStateException("Cannot complete at state: " + this.state);
        }
        this.state = TaskState.COMPLETED;
        this.currentStep = TaskStep.COMPLETED;
        addEvent(TaskCompletedEvent.builder()
                .taskId(taskId)
                .taskType(taskType)
                .build());
    }

    public void fail(String errorCode, String errorReason) {
        this.state = TaskState.FAILED;
        this.errorCode = errorCode;
        this.errorReason = errorReason;
        addEvent(TaskFailedEvent.builder()
                .taskId(taskId)
                .taskType(taskType)
                .errorCode(errorCode)
                .errorReason(errorReason)
                .build());
    }

    public void cancel() {
        if (this.state == TaskState.COMPLETED || this.state == TaskState.CANCELLED) {
            throw new IllegalStateException("Cannot cancel at state: " + this.state);
        }
        this.state = TaskState.CANCELLED;
        addEvent(TaskCancelledEvent.builder()
                .taskId(taskId)
                .taskType(taskType)
                .build());
    }

    public boolean canRetry() {
        return this.state == TaskState.FAILED && this.retryCount < this.maxRetries;
    }

    public void retry() {
        if (!canRetry()) {
            throw new IllegalStateException("Cannot retry at state: " + this.state);
        }
        this.retryCount++;
        this.state = TaskState.PENDING;
        this.currentStep = TaskStep.INIT;
        this.errorCode = null;
        this.errorReason = null;
        addEvent(TaskRetriedEvent.builder()
                .taskId(taskId)
                .retryCount(this.retryCount)
                .build());
    }
}
