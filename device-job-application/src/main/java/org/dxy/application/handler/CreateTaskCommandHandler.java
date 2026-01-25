package org.dxy.application.handler;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.command.task.CreateTaskCommand;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.port.TaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/1/25 22:29
 */
@Service
@RequiredArgsConstructor
public class CreateTaskCommandHandler implements CommandHandler<CreateTaskCommand> {
    private final TaskRepository taskRepository;
    @Transactional
    @Override
    public void handle(CreateTaskCommand command) {
        Task task = Task.create(command);
        taskRepository.save(task);

    }
}
