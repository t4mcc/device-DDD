package org.dxy.application.handler.task;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import org.dxy.application.handler.CommandHandler;
import org.dxy.domain.command.task.CreateTaskCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.factory.TaskFactory;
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
 * @description 创建任务命令处理器
 * @author dxy
 * @createTime 2026/1/25 22:29
 */
@Service
@RequiredArgsConstructor
public class CreateTaskCommandHandler implements CommandHandler<CreateTaskCommand> {
    private final TaskFactory taskFactory;
    private final TaskRepository taskRepository;
    private final EventBus eventBus;
    private final EventRepository eventRepository;


    @Transactional
    @Override
    public void handle(CreateTaskCommand command) {
        TaskAggregate taskAggregate = taskFactory.build(command);
        // 保存聚合
        taskRepository.save(taskAggregate);
        // 提取事件
        List<DomainEvent> events = taskAggregate.pullDomainEvents();
        // 创建事件副本用于发布
        List<DomainEvent> eventsCopy = new ArrayList<>(events);

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                // 使用事务提交前保存的事件副本
                eventsCopy.forEach(eventBus::post);
                // 保存事件
                eventRepository.save(eventsCopy);
                // 清理事件
                taskAggregate.clearDomainEvents();
            }
        });
    }
}