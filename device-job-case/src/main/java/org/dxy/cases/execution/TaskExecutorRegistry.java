package org.dxy.cases.execution;

import org.dxy.domain.model.vo.TaskType;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 按 TaskType 选择执行器。
 */
@Component
public class TaskExecutorRegistry {

    private final Map<TaskType, TaskExecutor> executors = new EnumMap<>(TaskType.class);

    public TaskExecutorRegistry(List<TaskExecutor> executorList) {
        for (TaskExecutor executor : executorList) {
            for (TaskType taskType : TaskType.values()) {
                if (executor.supports(taskType)) {
                    executors.put(taskType, executor);
                }
            }
        }
    }

    public TaskExecutor get(TaskType taskType) {
        return executors.get(taskType);
    }
}
