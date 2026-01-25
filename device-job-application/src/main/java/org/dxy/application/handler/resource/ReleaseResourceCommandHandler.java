package org.dxy.application.handler.resource;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import org.dxy.application.handler.CommandHandler;
import org.dxy.domain.command.resource.ReleaseResourceCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Resource;
import org.dxy.domain.port.EventRepository;
import org.dxy.domain.port.ResourceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.List;

/**
 * @description 释放资源命令处理器
 * @author dxy
 * @createTime 2026/1/25 22:29
 */
@Service
@RequiredArgsConstructor
public class ReleaseResourceCommandHandler implements CommandHandler<ReleaseResourceCommand> {
    private final ResourceRepository resourceRepository;
    private final EventBus eventBus;
    private final EventRepository eventRepository;

    @Transactional
    @Override
    public void handle(ReleaseResourceCommand command) {
        Resource resource = resourceRepository.findById(command.resourceId());
        resource.release(command);
        resourceRepository.save(resource);
        
        List<DomainEvent> events = resource.pullDomainEvents();
        List<DomainEvent> eventsCopy = new ArrayList<>(events);

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                eventsCopy.forEach(eventBus::post);
                eventRepository.save(eventsCopy);
            }
        });
    }
}