package org.dxy.application.saga;

public enum TaskWorkflowStatus {
    CREATED,
    RESOURCES_ALLOCATED,
    DISC_MOVED,
    BURNING,
    COMPLETED,
    FAILED
}
