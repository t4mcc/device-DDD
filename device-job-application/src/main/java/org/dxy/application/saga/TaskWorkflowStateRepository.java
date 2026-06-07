package org.dxy.application.saga;

import org.dxy.domain.model.vo.id.TaskId;

public interface TaskWorkflowStateRepository {
    void save(TaskWorkflowState state);
    TaskWorkflowState load(TaskId taskId);
    void update(TaskWorkflowState state);
}
