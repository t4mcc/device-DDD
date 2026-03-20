package org.dxy.application.handler.burn;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.handler.CommandHandler;
import org.dxy.application.port.WaitingQueueService;
import org.dxy.application.service.ResourceAllocationService;
import org.dxy.domain.command.resource.AssignResourceCommand;
import org.dxy.domain.command.task.StartBurnTaskCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.BurnTaskAggregate;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.port.repository.EventRepository;
import org.dxy.domain.repository.BurnTaskRepository;
import org.dxy.type.dto.AllocationResult;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.List;

/**
 * @ description: 开始刻录任务命令处理器
 * @ author: dxy
 * @ createTime: 2026/3/16 23:05
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StartBurnTaskCommandHandler implements CommandHandler<StartBurnTaskCommand> {
    
    private final BurnTaskRepository burnTaskRepository;
    private final EventBus eventBus;
    private final EventRepository eventRepository;
    private final ResourceAllocationService resourceAllocationService;
    private final WaitingQueueService waitingQueueService;



    @Transactional
    @Override
    public void handle(StartBurnTaskCommand command) {
        TaskId taskId = command.taskId();

        // 1 加载聚合
        BurnTaskAggregate aggregate = burnTaskRepository.findById(taskId)
                .orElseThrow(() -> new IllegalArgumentException("刻录任务不存在: " + taskId));

        // 2 分配资源（Saga阶段核心逻辑）
        AllocationResult result = resourceAllocationService.allocate();

        if (!result.isSuccess()) {
            log.info("资源分配失败，任务进入等待队列: {}, 原因: {}", taskId, result.getReason());
            // 👉 放入等待队列（你现有 Redis 逻辑）
            waitingQueueService.enqueue(taskId);
            return;
        }

        // 3 聚合内部完成资源绑定
        AssignResourceCommand command1 = AssignResourceCommand.builder()
                .discId(DiscId.of(result.getDiscId()))
                .driveId(DriveId.of(result.getDriveId()))
                .build();
        aggregate.assignResource(command1);

        // 4 启动任务（状态流转）
        aggregate.start();

        // 5 持久化
        burnTaskRepository.save(aggregate);

        // 6 发布领域事件（事务提交后）
        publishEventsAfterCommit(aggregate);
    }

    private void publishEventsAfterCommit(BurnTaskAggregate aggregate) {

        List<DomainEvent> events = new ArrayList<>(aggregate.pullDomainEvents());

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                events.forEach(eventBus::post);
                eventRepository.save(events);
            }
        });
    }
}