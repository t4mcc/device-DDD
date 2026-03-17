package org.dxy.application.handler.task;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import org.dxy.application.handler.CommandHandler;
import org.dxy.domain.command.task.RequestTaskRetryCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.TaskAggregate;
import org.dxy.domain.port.repository.EventRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.List;

/**
 * @description 请求任务重试命令处理器
 * @author dxy
 * @createTime 2026/1/25 22:29
 */
@Service
@RequiredArgsConstructor
public class RequestTaskRetryCommandHandler implements CommandHandler<RequestTaskRetryCommand> {
    private final TaskRepository taskRepository;
    private final EventBus eventBus;
    private final EventRepository eventRepository;

    @Transactional
    @Override
    public void handle(RequestTaskRetryCommand command) {
        TaskAggregate taskAggregate = taskRepository.findById(command.taskId());
        taskAggregate.requestRetry(command);
        taskRepository.save(taskAggregate);
        
        List<DomainEvent> events = taskAggregate.pullDomainEvents();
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