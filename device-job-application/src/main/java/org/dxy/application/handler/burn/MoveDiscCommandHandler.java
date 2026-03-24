package org.dxy.application.handler.burn;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.handler.CommandHandler;
import org.dxy.domain.command.resource.DiscMoveCommand;
import org.dxy.domain.command.task.MoveDiscCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.BurnTaskAggregate;
import org.dxy.domain.port.repository.EventRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.domain.service.DiscMoveDomainService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.List;

/**
 * @ description: 移盘命令处理器
 * @ author: dxy
 * @ createTime: 2026/3/16 23:06
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MoveDiscCommandHandler implements CommandHandler<MoveDiscCommand> {

    private final EventBus eventBus;
    private final EventRepository eventRepository;
    private final DiscMoveDomainService discMoveDomainService;
    private final TaskRepository taskRepository;


    @Override
    public void handle(MoveDiscCommand command) {
        log.info("处理移盘命令: command：{}", command);
        try {
            // 模拟移盘操作
            List<DomainEvent> events = discMoveDomainService.autoMoveDiscToDriveWithTask(command.taskId());

            BurnTaskAggregate burnTaskAggregate = taskRepository.findBurnTaskById(command.taskId());
            burnTaskAggregate.markPicking();
            taskRepository.updateBurnTask(burnTaskAggregate);

            List<DomainEvent> eventsCopy = new ArrayList<>(events);

            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    eventsCopy.forEach(eventBus::post);
                    eventRepository.save(eventsCopy);
                }
            });

        } catch (Exception e) {

        }
    }


}