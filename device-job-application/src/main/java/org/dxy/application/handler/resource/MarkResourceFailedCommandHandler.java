package org.dxy.application.handler.resource;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import org.dxy.application.handler.CommandHandler;
import org.dxy.domain.command.resource.MarkResourceFailedCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.DeviceResourceAggregate;
import org.dxy.domain.port.repository.EventRepository;
import org.dxy.domain.port.repository.ResourceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.List;

/**
 * @description 标记资源故障命令处理器
 * @author dxy
 * @createTime 2026/1/25 22:29
 */
@Service
@RequiredArgsConstructor
public class MarkResourceFailedCommandHandler implements CommandHandler<MarkResourceFailedCommand> {
    private final ResourceRepository resourceRepository;
    private final EventBus eventBus;
    private final EventRepository eventRepository;

    @Transactional
    @Override
    public void handle(MarkResourceFailedCommand command) {
        DeviceResourceAggregate deviceResourceAggregate = resourceRepository.findById(command.resourceId());
        deviceResourceAggregate.fail(command);
        resourceRepository.save(deviceResourceAggregate);
        
        List<DomainEvent> events = deviceResourceAggregate.pullDomainEvents();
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