package org.dxy.application.handler;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/3/19 23:36
 */

import com.google.common.eventbus.EventBus;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.port.repository.EventRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.List;

/**
 * 支持事务后自动发布聚合事件的 CommandHandler 基类
 */
public abstract class AbstractCommandHandler<TCommand> implements CommandHandler<TCommand> {

    protected final EventBus eventBus;
    protected final EventRepository eventRepository;

    protected AbstractCommandHandler(EventBus eventBus, EventRepository eventRepository) {
        this.eventBus = eventBus;
        this.eventRepository = eventRepository;
    }

    /**
     * 执行命令，由子类实现业务逻辑
     */
    protected abstract void execute(TCommand command);

    @Override
    @Transactional
    public final void handle(TCommand command) {
        execute(command);
    }

    /**
     * 统一发布聚合事件
     */
    protected void publishEventsFromAggregate(AggregateRoot aggregate) {
        List<DomainEvent> events = aggregate.pullDomainEvents();
        if (events.isEmpty()) return;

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
