package org.dxy.cases.process;

import org.dxy.type.constant.TaskType;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 流程定义注册表：TaskType → ProcessDefinition，definitionKey → ProcessDefinition。
 */
@Component
public class ProcessDefinitionRegistry {

    private final Map<String, ProcessDefinition> byKey = new HashMap<>();
    private final Map<TaskType, ProcessDefinition> byType = new EnumMap<>(TaskType.class);

    public ProcessDefinitionRegistry(List<ProcessDefinition> definitions) {
        for (ProcessDefinition definition : definitions) {
            byKey.put(definition.key(), definition);
            for (TaskType taskType : definition.taskTypes()) {
                byType.put(taskType, definition);
            }
        }
    }

    public ProcessDefinition forKey(String key) {
        return key == null ? null : byKey.get(key);
    }

    public ProcessDefinition forTaskType(TaskType taskType) {
        return taskType == null ? null : byType.get(taskType);
    }
}
