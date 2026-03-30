package org.dxy.application.saga;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.handler.CommandDispatcher;
import org.dxy.domain.command.task.*;
import org.dxy.domain.event.task.*;
import org.dxy.domain.model.aggregate.BurnTaskAggregate;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.port.RobotArmControl;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.domain.repository.BurnTaskRepository;
import org.dxy.type.constant.BurnStep;
import org.dxy.type.dto.DeviceResult;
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
public class BurnTaskProcessManager {
    private final IdGenerator idGenerator;
    private final BurnTaskRepository burnTaskRepository;
    private final CommandDispatcher commandDispatcher;
    private final RobotArmControl robotArmControl;
    private final EventBus eventBus;

    /**
     * 开始刻录任务流程
     */
    public void startBurnTask() {
        Long id = idGenerator.generateId();
        TaskId taskId = TaskId.of(id);
        BurnTaskAggregate aggregate = BurnTaskAggregate.create(taskId);

        burnTaskRepository.save(aggregate);

        // 自动执行移盘
        MoveDiscCommand command = new MoveDiscCommand(aggregate.getTaskId());
        commandDispatcher.dispatch(command);
    }


    @EventListener
    public void on(DiscReadyForMoveEvent event) {
        TaskId taskId = event.taskId();
        DiscId discId = event.discId();
        DriveId driveId = event.driveId();

        try {
            // 1️⃣ 调用设备
            DeviceResult result = robotArmControl.placeDiscToDrive(discId, driveId);

            // 2️⃣ 根据结果发布事件
            if (result.isSuccess()) {
                eventBus.post(
                        DiscMoveSucceededEvent.builder()
                                .taskId(taskId)
                                .discId(discId)
                                .driveId(driveId)
                                .build()
                );
            } else {
                // 构建失败事件
                eventBus.post(
                        DiscMoveFailedEvent.builder()
                                .taskId(taskId)
                                .discId(discId)
                                .driveId(driveId)
                                .reason(result.getMessage() != null ? result.getMessage() : "Unknown error")
                                .errorCode(result.getErrorCode())
                                .build()
                );
            }
        } catch (Exception e) {
            // 3️⃣ 捕获异常，发布失败事件，并可进入重试或死信队列
            eventBus.post(
                    DiscMoveFailedEvent.builder()
                            .taskId(taskId)
                            .discId(discId)
                            .driveId(driveId)
                            .reason(e.getMessage() != null ? e.getMessage() : "Exception during device operation")
                            .errorCode("DEVICE_EXCEPTION")
                            .build()
            );

            // TODO: 可以把 taskId/discId 放入重试队列或死信队列
            log.error("Disc move failed for discId={} driveId={}, taskId={}", discId, driveId, taskId, e);
        }
    }
    
    /**
     * 监听移盘完成事件，自动开始刻录
     */
    @EventListener
    public void on(DiscMoveSucceededEvent event) {
        log.info("移盘已成功,event:{}", event);

        TaskId taskId = event.taskId();

        // 1️⃣ 加载聚合（保证状态一致性）
        BurnTaskAggregate aggregate = burnTaskRepository.findById(taskId)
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
    public void on(DiscPlacedIntoDriveEvent event) {
        log.info("任务 {} 光盘已就绪，准备下发刻录命令", event.taskId());
        StartBurnCommand command = new StartBurnCommand(event.taskId());
        commandDispatcher.dispatch(command);
    }




    @EventListener
    public void on(DiscMoveFailedEvent event) {
        log.info("移盘已失败,event:{}", event);

        TaskId taskId = event.taskId();

        BurnTaskAggregate aggregate = burnTaskRepository.findById(taskId)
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
    
    /**
     * 监听刻录完成事件，自动开始校验
     */
    @EventListener
    public void on(BurnCompletedEvent event) {
        TaskId taskId = event.taskId();

        BurnTaskAggregate aggregate = burnTaskRepository.findById(taskId)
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
    

    
    /**
     * 监听还盘完成事件，任务结束
     */
    @EventListener
    public void on(DiscReturnedEvent event) {

    }
    
    /**
     * 监听任务失败事件，执行补偿逻辑
     */
    @EventListener
    public void on(BurnTaskFailedEvent event) {

    }

}