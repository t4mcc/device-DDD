package org.dxy.application.handler.task;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import org.dxy.application.handler.CommandHandler;
import org.dxy.domain.command.task.StartBurnCommand;
import org.dxy.domain.model.aggregate.BurnTaskAggregate;
import org.dxy.domain.port.EventRepository;
import org.dxy.domain.port.TaskRepository;
import org.springframework.stereotype.Service;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/2/22 17:23
 */
@Service
@RequiredArgsConstructor
public class StartBurnCommandHandler implements CommandHandler<StartBurnCommand> {
    private final TaskRepository taskRepository;
    private final EventBus eventBus;
    private final EventRepository eventRepository;

    @Override
    public void handle(StartBurnCommand command) {
//        BurnTaskAggregate burnTaskAggregate = taskRepository.load(command.taskId());
//        burnTaskAggregate.startBurn(command);
    }
}
