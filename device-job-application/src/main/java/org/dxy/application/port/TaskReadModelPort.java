package org.dxy.application.port;

import org.dxy.domain.model.vo.ResourceAllocation;
import org.dxy.domain.model.vo.id.TaskId;

public interface TaskReadModelPort {

    void saveCreated(TaskId taskId, String taskType);

    void saveResourcesAllocated(TaskId taskId, ResourceAllocation allocation, String taskType);

    void saveMovingCompleted(TaskId taskId);

    void saveBurnStarted(TaskId taskId, String taskType);

    void saveBurnCompleted(TaskId taskId);

    void saveReturnCompleted(TaskId taskId, String taskType);

    void updateGroupStatus(TaskId taskId, String status);
}
