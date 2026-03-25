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
    
//    private final StartBurnTaskCommandHandler startBurnTaskCommandHandler;
//    private final MoveDiscCommandHandler moveDiscCommandHandler;
//    private final CompleteBurnCommandHandler completeBurnCommandHandler;
//    private final CompleteVerifyCommandHandler completeVerifyCommandHandler;
//    private final ReturnDiscCommandHandler returnDiscCommandHandler;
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


    @EventListener   // 或 @KafkaListener 等
    public void on(DiscMoveStartedEvent event) {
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
        log.info("监听到移盘完成事件，任务ID: {}，当前步骤: {}，开始刻录", 
                event.taskId(), event.step());
        
        // 验证步骤合法性
        if (event.step() != BurnStep.LOAD_DISC) {
            log.warn("步骤不匹配，期望: {}, 实际: {}", BurnStep.LOAD_DISC, event.step());
            return;
        }
        
        // 模拟刻录准备延迟
        simulateDelay(1000, "刻录准备");
        
        // 自动开始刻录
        StartBurnCommand command = new StartBurnCommand(event.taskId());
        startBurnCommandHandler.handle(command);
    }
    
    /**
     * 监听刻录开始事件，模拟刻录过程并自动完成
     */
    @EventListener
    public void on(BurnStartedEvent event) {
        log.info("监听到刻录开始事件，任务ID: {}，当前步骤: {}，模拟刻录过程", 
                event.taskId(), event.step());
        
        // 验证步骤合法性
        if (event.step() != BurnStep.BURN) {
            log.warn("步骤不匹配，期望: {}, 实际: {}", BurnStep.BURN, event.step());
            return;
        }
        
        // 模拟刻录过程延迟
        simulateDelay(3000, "刻录进行中");
        
        // 自动完成刻录
        CompleteBurnCommand command = new CompleteBurnCommand(event.taskId());
        completeBurnCommandHandler.handle(command);
    }
    
    /**
     * 监听刻录完成事件，自动开始校验
     */
    @EventListener
    public void on(BurnCompletedEvent event) {
        log.info("监听到刻录完成事件，任务ID: {}，当前步骤: {}，开始校验", 
                event.taskId(), event.step());
        
        // 验证步骤合法性
        if (event.step() != BurnStep.VERIFY) {
            log.warn("步骤不匹配，期望: {}, 实际: {}", BurnStep.VERIFY, event.step());
            return;
        }
        
        // 模拟校验过程延迟
        simulateDelay(2000, "校验进行中");
        
        // 自动完成校验
        CompleteVerifyCommand command = new CompleteVerifyCommand(event.taskId());
        completeVerifyCommandHandler.handle(command);
    }
    
    /**
     * 监听校验完成事件，自动还盘
     */
    @EventListener
    public void on(VerifyCompletedEvent event) {
        log.info("监听到校验完成事件，任务ID: {}，当前步骤: {}，开始还盘", 
                event.taskId(), event.step());
        
        // 验证步骤合法性
        if (event.step() != BurnStep.RETURN_DISC) {
            log.warn("步骤不匹配，期望: {}, 实际: {}", BurnStep.RETURN_DISC, event.step());
            return;
        }
        
        // 模拟还盘操作延迟
        simulateDelay(1000, "还盘操作");
        
        // 自动还盘
        ReturnDiscCommand command = new ReturnDiscCommand(event.taskId());
        returnDiscCommandHandler.handle(command);
    }
    
    /**
     * 监听还盘完成事件，任务结束
     */
    @EventListener
    public void on(DiscReturnedEvent event) {
        log.info("监听到还盘完成事件，任务ID: {}，当前步骤: {}，刻录任务完成", 
                event.taskId(), event.step());
        
        // 验证步骤合法性
        if (event.step() != BurnStep.FINISHED) {
            log.warn("步骤不匹配，期望: {}, 实际: {}", BurnStep.FINISHED, event.step());
        }
        
        log.info("刻录任务流程完成，任务ID: {}", event.taskId());
    }
    
    /**
     * 监听任务失败事件，执行补偿逻辑
     */
    @EventListener
    public void on(BurnTaskFailedEvent event) {
        log.error("监听到刻录任务失败事件，任务ID: {}，当前步骤: {}，失败原因: {}", 
                event.taskId(), event.step(), event.reason());
        
        // 根据失败时的步骤执行相应的补偿逻辑
        executeCompensation(event);
    }
    
    /**
     * 执行补偿逻辑
     */
    private void executeCompensation(BurnTaskFailedEvent event) {
        BurnStep failedStep = event.step();
        
        log.info("开始执行补偿逻辑，失败步骤: {}", failedStep);
        
        switch (failedStep) {
            case BURN, VERIFY -> {
                // 如果在刻录或校验阶段失败，需要还盘
                log.info("刻录/校验失败，执行还盘补偿");
                ReturnDiscCommand compensateCommand = new ReturnDiscCommand(event.taskId());
                returnDiscCommandHandler.handle(compensateCommand);
            }
            case LOAD_DISC -> {
                // 如果在放盘阶段失败，可能需要清理资源
                log.info("放盘失败，清理资源");
                // 这里可以添加资源清理逻辑
            }
            default -> {
                log.info("其他步骤失败，无需特殊补偿");
            }
        }
    }
    
    /**
     * 模拟操作延迟
     */
    private void simulateDelay(long millis, String operation) {
        try {
            log.debug("{}中，等待{}ms", operation, millis);
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("{}被中断", operation);
        }
    }
}