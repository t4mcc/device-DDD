package org.dxy.application.saga;

import org.dxy.domain.model.vo.ResourceAllocation;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.TaskType;

public class TaskWorkflowState {

    private final TaskId taskId;
    private final TaskType taskType;
    private TaskWorkflowStatus status;
    private ResourceAllocation allocation;
    private String errorReason;

    public TaskWorkflowState(TaskId taskId, TaskType taskType) {
        this.taskId = taskId;
        this.taskType = taskType;
        this.status = TaskWorkflowStatus.CREATED;
    }

    public void markResourcesAllocated(ResourceAllocation allocation) {
        if (this.status != TaskWorkflowStatus.CREATED) {
            throw new IllegalStateException(
                    "Expected CREATED but was " + this.status + " for task " + taskId);
        }
        this.status = TaskWorkflowStatus.RESOURCES_ALLOCATED;
        this.allocation = allocation;
    }

    public void markDiscMoved() {
        if (this.status != TaskWorkflowStatus.RESOURCES_ALLOCATED) {
            throw new IllegalStateException(
                    "Expected RESOURCES_ALLOCATED but was " + this.status + " for task " + taskId);
        }
        this.status = TaskWorkflowStatus.DISC_MOVED;
    }

    public void markBurning() {
        if (this.status != TaskWorkflowStatus.DISC_MOVED) {
            throw new IllegalStateException(
                    "Expected DISC_MOVED but was " + this.status + " for task " + taskId);
        }
        this.status = TaskWorkflowStatus.BURNING;
    }

    public void markCompleted() {
        if (this.status != TaskWorkflowStatus.BURNING) {
            throw new IllegalStateException(
                    "Expected BURNING but was " + this.status + " for task " + taskId);
        }
        this.status = TaskWorkflowStatus.COMPLETED;
    }

    public void markFailed(String reason) {
        this.status = TaskWorkflowStatus.FAILED;
        this.errorReason = reason;
    }

    public TaskId getTaskId() { return taskId; }
    public TaskType getTaskType() { return taskType; }
    public TaskWorkflowStatus getStatus() { return status; }
    public ResourceAllocation getAllocation() { return allocation; }
    public String getErrorReason() { return errorReason; }
}
