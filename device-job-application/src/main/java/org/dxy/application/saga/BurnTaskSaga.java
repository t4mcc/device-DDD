package org.dxy.application.saga;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.handler.CommandDispatcher;
import org.dxy.domain.command.burn.DiscMoveCommand;
import org.dxy.domain.event.burn.*;
import org.dxy.domain.model.aggregate.BurnTask;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.port.RobotArmControl;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.domain.repository.BurnTaskRepository;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * @ description: 刻录任务流程管理器 - Saga模式
 * @ author: dxy
 * @ createTime: 2026/3/17 
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BurnTaskSaga {
    private final IdGenerator idGenerator;
    private final BurnTaskRepository burnTaskRepository;
    private final CommandDispatcher commandDispatcher;
    private final RobotArmControl robotArmControl;
    private final EventBus eventBus;



    @EventListener
    public void on(DiscsMovedInEvent event) {

        DiscMoveCommand.builder()
                .taskId(event.taskId())
                .driveId(event.driveId())
                .taskId(event.taskId())
                .build();
        eventBus.post(event);


    }
    
    /**
     * 监听移盘完成事件，自动开始刻录
     */
    @EventListener
    public void on(DiscsMoveInFailedEvent event) {
        log.info("移盘已成功,event:{}", event);

        TaskId taskId = event.taskId();

        // 1️⃣ 加载聚合（保证状态一致性）
        BurnTask aggregate = burnTaskRepository.findById(taskId)
                .orElseThrow(() -> new IllegalStateException("任务不存在"));

        // 2️⃣ 让聚合推进状态
        aggregate.onDiscMoveSucceeded(event.discId(), event.driveId());

        burnTaskRepository.save(aggregate);

//        // 3️⃣ 下发“开始刻录”命令
//        StartBurnCommand command = new StartBurnCommand(taskId);
//        commandDispatcher.dispatch(command);
    }




    // 业务层监听事件，下发命令
    @EventListener
    public void on(BurningCompletedEvent event) {
        log.info("任务 {} 光盘已就绪，准备下发刻录命令", event.taskId());
        StartBurnCommand command = new StartBurnCommand(event.taskId());
        commandDispatcher.dispatch(command);
    }




    @EventListener
    public void on(BurningFailedEvent event) {
        log.info("移盘已失败,event:{}", event);

        TaskId taskId = event.taskId();

        BurnTask aggregate = burnTaskRepository.findById(taskId)
                .orElseThrow(() -> new IllegalStateException("任务不存在"));

        // 1️⃣ 更新聚合状态（记录失败）
        aggregate.onDiscMoveFailed(
                event.discId(),
                event.driveId(),
                event.reason(),
                event.errorCode()
        );

        burnTaskRepository.save(aggregate);

        // 2️⃣ 决策：是否重试
        if (aggregate.canRetryMove()) {
            log.info("准备重试移盘, taskId={}", taskId);

            MoveDiscCommand retryCommand = new MoveDiscCommand(taskId);
            commandDispatcher.dispatch(retryCommand);

        } else {
            // 3️⃣ 流程终止 / 进入人工处理
            log.warn("移盘失败且不可重试, taskId={}", taskId);

//            eventBus.post(
//                    BurnTaskFailedEvent.builder()
//                            .taskId(taskId)
//                            .reason("移盘失败且超过重试次数")
//                            .build()
//            );
        }
    }
    

    @EventListener
    public void on(DiscsMovedOutEvent event) {
        TaskId taskId = event.taskId();

        BurnTask aggregate = burnTaskRepository.findById(taskId)
                .orElseThrow(() -> new IllegalStateException("任务不存在"));

        aggregate.startReturningDisc();
        burnTaskRepository.save(aggregate);

        // 构建还盘命令
        ReturnDiscCommand command = ReturnDiscCommand.builder()
                .taskId(taskId)
                .discId(aggregate.getDiscId())
                .driveId(aggregate.getDriveId())
                .build();

        commandDispatcher.dispatch(command);

        log.info("任务 {} 刻录完成，已触发还盘命令", taskId);
    }
    

    

    @EventListener
    public void on(DiscsMoveOutFailedEvent event) {

    }
    


}