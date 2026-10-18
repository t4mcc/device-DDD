package org.dxy.cases.saga;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.vo.id.TaskId;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Saga 状态存储：内存缓存 + 持久化（写穿）。
 * <p>缓存保证运行期保留 {@code MovePlan} 游标；重启后由仓储重建。</p>
 */
@Component
@RequiredArgsConstructor
public class SagaStateStore {

    private final Map<Long, SagaState> cache = new ConcurrentHashMap<>();
    private final SagaStateRepository repository;

    public void put(SagaState state) {
        cache.put(state.getTaskId().value(), state);
        repository.save(state);
    }

    public SagaState get(TaskId taskId) {
        if (taskId == null) {
            return null;
        }
        SagaState state = cache.get(taskId.value());
        if (state == null) {
            state = repository.load(taskId);
            if (state != null) {
                cache.put(taskId.value(), state);
            }
        }
        return state;
    }

    public void save(SagaState state) {
        put(state);
    }

    public void remove(TaskId taskId) {
        if (taskId == null) {
            return;
        }
        cache.remove(taskId.value());
        repository.delete(taskId);
    }

    public List<SagaState> findRunning() {
        return repository.findRunning();
    }
}
