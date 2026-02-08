package org.dxy.domain.factory;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.command.task.CreateTaskCommand;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.ResourceRequirement;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.policy.TaskResourceRequirementPolicy;
import org.dxy.domain.port.IdGenerator;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.List;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/2/4 22:41
 */
@Component
@RequiredArgsConstructor
public class TaskFactory {
    private final IdGenerator idGenerator;
    private final TaskResourceRequirementPolicy policy;

    public Task build(CreateTaskCommand command) {
        TaskId taskId = TaskId.of(idGenerator.generate());
        List<ResourceRequirement> requirements =
                CollectionUtils.isEmpty(command.customResourceRequirements())
                        ? policy.requirementsFor(command.taskType())
                        : command.customResourceRequirements();
        return Task.create(taskId, command);
    }
}
