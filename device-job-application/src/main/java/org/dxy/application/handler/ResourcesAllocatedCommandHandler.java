package org.dxy.application.handler;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import org.dxy.domain.command.burn.ResourcesAllocatedCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.domain.service.DiscMoveDomainService;
import org.springframework.context.annotation.Lazy;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component("ResourcesAllocatedCommand")
@RequiredArgsConstructor
public class ResourcesAllocatedCommandHandler implements CommandHandler<ResourcesAllocatedCommand> {

    private final TaskRepository taskRepository;
    private final DiscMoveDomainService discMoveDomainService;
    @Lazy @Autowired private EventBus eventBus;



    @Override
    @Transactional
    public void handle(ResourcesAllocatedCommand command) {
        Task task = taskRepository.load(command.taskId());
        discMoveDomainService.tryAllocateResources(task);
        taskRepository.update(task);
        List<DomainEvent> events = task.pullEvents();
        if (!events.isEmpty()) {
            eventBus.post(events);
        }
    }
}
