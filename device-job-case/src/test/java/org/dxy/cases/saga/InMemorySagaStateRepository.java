package org.dxy.cases.saga;

import org.dxy.domain.model.vo.id.TaskId;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 测试用内存仓储。 */
public class InMemorySagaStateRepository implements SagaStateRepository {

    private final Map<Long, SagaState> states = new HashMap<>();

    @Override
    public void save(SagaState state) {
        states.put(state.getTaskId().value(), state);
    }

    @Override
    public SagaState load(TaskId taskId) {
        return taskId == null ? null : states.get(taskId.value());
    }

    @Override
    public void delete(TaskId taskId) {
        if (taskId != null) {
            states.remove(taskId.value());
        }
    }

    @Override
    public List<SagaState> findRunning() {
        return states.values().stream()
                .filter(s -> s.getStatus() == SagaStatus.RUNNING)
                .toList();
    }
}
