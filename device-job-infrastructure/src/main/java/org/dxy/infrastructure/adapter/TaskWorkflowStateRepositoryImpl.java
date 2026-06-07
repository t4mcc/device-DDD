package org.dxy.infrastructure.adapter;

import org.dxy.application.saga.TaskWorkflowState;
import org.dxy.application.saga.TaskWorkflowStateRepository;
import org.dxy.domain.model.vo.id.TaskId;
import org.springframework.stereotype.Repository;

import java.util.concurrent.ConcurrentHashMap;

@Repository
public class TaskWorkflowStateRepositoryImpl implements TaskWorkflowStateRepository {

    private final ConcurrentHashMap<Long, TaskWorkflowState> store = new ConcurrentHashMap<>();

    @Override
    public void save(TaskWorkflowState state) {
        store.put(state.getTaskId().value(), state);
    }

    @Override
    public TaskWorkflowState load(TaskId taskId) {
        return store.get(taskId.value());
    }

    @Override
    public void update(TaskWorkflowState state) {
        store.put(state.getTaskId().value(), state);
    }
}
