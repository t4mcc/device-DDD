package org.dxy.cases.scheduling.resource;

import org.dxy.domain.model.vo.TaskType;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 任务资源策略选择器。
 */
@Component
public class TaskResourceSelector {

    private final Map<TaskType, TaskResourceStrategy> strategies = new EnumMap<>(TaskType.class);

    public TaskResourceSelector(List<TaskResourceStrategy> strategyList) {
        for (TaskResourceStrategy strategy : strategyList) {
            for (TaskType taskType : TaskType.values()) {
                if (strategy.supports(taskType)) {
                    strategies.put(taskType, strategy);
                }
            }
        }
    }

    public TaskResourceStrategy select(TaskType taskType) {
        return strategies.get(taskType);
    }
}
