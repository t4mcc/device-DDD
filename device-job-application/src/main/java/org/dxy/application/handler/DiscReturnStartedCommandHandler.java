package org.dxy.application.handler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.command.burn.DiscReturnStartedCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.port.repository.TaskRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.google.common.eventbus.EventBus;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component("DiscReturnStartedCommand")
@RequiredArgsConstructor
public class DiscReturnStartedCommandHandler
        implements CommandHandler<DiscReturnStartedCommand> {

    private final TaskRepository taskRepository;

    @Lazy
    @Autowired
    private EventBus eventBus;

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handle(DiscReturnStartedCommand command) {
        Task task = taskRepository.load(command.taskId());
        task.handle(command);
        taskRepository.update(task);

        List<DomainEvent> events = new ArrayList<>(task.pullEvents());
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        events.forEach(eventBus::post);
                    }
                }
        );
    }
}
