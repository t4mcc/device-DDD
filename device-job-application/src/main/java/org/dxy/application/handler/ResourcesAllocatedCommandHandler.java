package org.dxy.application.handler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.command.burn.ResourcesAllocatedCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.domain.service.DiscMoveDomainService;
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
@Component("ResourcesAllocatedCommand")
@RequiredArgsConstructor
public class ResourcesAllocatedCommandHandler
        implements CommandHandler<ResourcesAllocatedCommand> {

    private final TaskRepository taskRepository;
    private final DiscMoveDomainService discMoveDomainService;

    @Lazy
    @Autowired
    private EventBus eventBus;

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handle(ResourcesAllocatedCommand command) {
        Task task = taskRepository.load(command.taskId());
        discMoveDomainService.tryAllocateResources(task);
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
