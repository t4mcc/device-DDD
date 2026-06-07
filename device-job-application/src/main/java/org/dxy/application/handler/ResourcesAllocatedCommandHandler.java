package org.dxy.application.handler;

import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.command.burn.ResourcesAllocatedCommand;
import org.dxy.domain.command.task.TaskFailedCommand;
import org.dxy.application.saga.event.ResourcesAllocatedEvent;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.domain.model.vo.ResourceAllocation;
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
public class ResourcesAllocatedCommandHandler
        implements CommandHandler<ResourcesAllocatedCommand> {

    private final TaskRepository taskRepository;
    private final DiscMoveDomainService discMoveDomainService;

    @Autowired @Lazy
    private CommandDispatcher dispatcher;

    @Autowired @Lazy
    private EventBus eventBus;

    public ResourcesAllocatedCommandHandler(TaskRepository taskRepository, DiscMoveDomainService discMoveDomainService) {
        this.taskRepository = taskRepository;
        this.discMoveDomainService = discMoveDomainService;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handle(ResourcesAllocatedCommand command) {
        Task task = taskRepository.load(command.taskId());

        ResourceAllocation resources = discMoveDomainService.allocate(task.getTaskId());
        if (resources == null) {
            log.warn("[Handler] 资源分配失败 | taskId={}", command.taskId());
            dispatcher.dispatch(TaskFailedCommand.builder()
                    .taskId(command.taskId()).taskType(task.getTaskType())
                    .errorCode("NO_RESOURCE").errorReason("no available disc or drive")
                    .build());
            return;
        }

        List<ResourcesAllocatedEvent> events = new ArrayList<>();
        events.add(ResourcesAllocatedEvent.builder()
                .taskId(task.getTaskId())
                .discId(resources.discId())
                .driveId(resources.driveId())
                .taskType(task.getTaskType())
                .build());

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
