package org.dxy.application.handler.burn;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.handler.CommandHandler;
import org.dxy.application.port.WaitingQueueService;
import org.dxy.domain.command.task.StartBurnTaskCommand;
import org.dxy.domain.model.aggregate.BurnTaskAggregate;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.port.repository.EventRepository;
import org.dxy.domain.repository.BurnTaskRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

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
    private final WaitingQueueService waitingQueueService;



    @Transactional
    @Override
    public void handle(StartBurnTaskCommand command) {
        TaskId taskId = command.taskId();

        // 1 加载聚合
        BurnTaskAggregate aggregate = burnTaskRepository.findById(taskId)
                .orElseThrow(() -> new IllegalArgumentException("刻录任务不存在: " + taskId));

        // 4 启动任务（状态流转）
        aggregate.start();

        // 5 持久化
        burnTaskRepository.save(aggregate);

    }
}