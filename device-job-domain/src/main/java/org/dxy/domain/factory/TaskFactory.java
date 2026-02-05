package org.dxy.domain.factory;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.command.task.CreateTaskCommand;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.port.IdGenerator;
import org.springframework.stereotype.Component;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/2/4 22:41
 */
@Component
@RequiredArgsConstructor
public class TaskFactory {
    private final IdGenerator idGenerator;

    public Task create(CreateTaskCommand command) {
        TaskId taskId = TaskId.of(idGenerator.generate());
        return Task.create(taskId, command);
    }
}
