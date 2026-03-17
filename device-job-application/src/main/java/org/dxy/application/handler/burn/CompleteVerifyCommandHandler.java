package org.dxy.application.handler.burn;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import org.dxy.application.handler.CommandHandler;
import org.dxy.domain.command.task.CompleteVerifyCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.BurnTaskAggregate;
import org.dxy.domain.port.repository.EventRepository;
import org.dxy.domain.repository.BurnTaskRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.List;

/**
 * @ description: 完成校验命令处理器
 * @ author: dxy
 * @ createTime: 2026/3/16 23:09
 */
@Component
@RequiredArgsConstructor
public class CompleteVerifyCommandHandler implements CommandHandler<CompleteVerifyCommand> {
    
    private final BurnTaskRepository burnTaskRepository;
    private final EventBus eventBus;
    private final EventRepository eventRepository;
    
    @Transactional
    @Override
    public void handle(CompleteVerifyCommand command) {
        BurnTaskAggregate aggregate = burnTaskRepository.findById(command.taskId())
                .orElseThrow(() -> new IllegalArgumentException("刻录任务不存在: " + command.taskId()));
        
        aggregate.verifyCompleted();
        burnTaskRepository.save(aggregate);
        
        List<DomainEvent> events = aggregate.pullDomainEvents();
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