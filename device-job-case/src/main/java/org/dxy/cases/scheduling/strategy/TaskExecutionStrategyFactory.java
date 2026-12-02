package org.dxy.cases.scheduling.strategy;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.execution.TaskExecutor;
import org.dxy.cases.execution.TaskExecutorRegistry;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.TaskType;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 任务执行策略工厂：优先使用按业务拆分的策略，其余任务回退到统一 TaskExecutor。
 */
@Component
@RequiredArgsConstructor
public class TaskExecutionStrategyFactory {

    private final Map<TaskType, TaskExecutionStrategy> strategies = new EnumMap<>(TaskType.class);
    private final TaskExecutorRegistry executorRegistry;

    public TaskExecutionStrategyFactory(List<TaskExecutionStrategy> strategyList,
                                        TaskExecutorRegistry executorRegistry) {
        this.executorRegistry = executorRegistry;
        for (TaskExecutionStrategy strategy : strategyList) {
            for (TaskType taskType : TaskType.values()) {
                if (strategy.supports(taskType)) {
                    strategies.put(taskType, strategy);
                }
            }
        }
    }

    public void execute(Task task) {
        TaskExecutionStrategy strategy = strategies.get(task.getTaskType());
        if (strategy != null) {
            strategy.execute(task);
            return;
        }
        TaskExecutor executor = executorRegistry.get(task.getTaskType());
        if (executor == null) {
            throw new IllegalStateException("未注册任务执行器: " + task.getTaskType());
        }
        executor.execute(task);
    }
}
