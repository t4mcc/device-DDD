package org.dxy.cases.saga;

import org.dxy.domain.model.vo.id.TaskId;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

/**
 * 流程实例状态存储（内存实现，演示用；生产可落库/Redis）。
 */
@Component
public class SagaStateStore {

    private final Map<Long, SagaState> states = new ConcurrentHashMap<>();

    public void put(SagaState state) {
        states.put(state.getTaskId().value(), state);
    }

    public SagaState get(TaskId taskId) {
        return taskId == null ? null : states.get(taskId.value());
    }

    public void remove(TaskId taskId) {
        if (taskId != null) {
            states.remove(taskId.value());
        }
    }
}
