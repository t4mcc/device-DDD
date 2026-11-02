package org.dxy.cases.creation;

import org.dxy.domain.model.vo.TaskType;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 按 TaskType 选择任务创建策略。
 */
@Component
public class TaskCreationStrategyRegistry {

    private final Map<TaskType, TaskCreationStrategy> strategies = new EnumMap<>(TaskType.class);

    public TaskCreationStrategyRegistry(List<TaskCreationStrategy> strategyList) {
        for (TaskCreationStrategy strategy : strategyList) {
            for (TaskType taskType : TaskType.values()) {
                if (strategy.supports(taskType)) {
                    strategies.put(taskType, strategy);
                }
            }
        }
    }

    public TaskCreationStrategy get(TaskType taskType) {
        TaskCreationStrategy strategy = strategies.get(taskType);
        if (strategy == null) {
            throw new IllegalArgumentException("未注册任务创建策略: " + taskType);
        }
        return strategy;
    }
}
