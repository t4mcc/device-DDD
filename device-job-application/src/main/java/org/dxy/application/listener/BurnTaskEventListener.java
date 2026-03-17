package org.dxy.application.listener;

import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.handler.burn.*;
import org.dxy.domain.command.task.*;
import org.dxy.domain.event.task.*;
import org.springframework.stereotype.Component;

/**
 * @ description: 刻录任务事件监听器
 * @ author: dxy
 * @ createTime: 2026/3/16 23:20
 * 
 * @deprecated 已被Saga模式替代，请使用 BurnTaskProcessManager 或 EnhancedBurnTaskProcessManager
 * @see org.dxy.application.saga.BurnTaskProcessManager
 * @see org.dxy.application.saga.EnhancedBurnTaskProcessManager
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BurnTaskEventListener {
    
    private final StartBurnTaskCommandHandler startBurnTaskCommandHandler;
    private final MoveDiscCommandHandler moveDiscCommandHandler;
    private final StartBurnCommandHandler startBurnCommandHandler;
    private final CompleteBurnCommandHandler completeBurnCommandHandler;
    private final CompleteVerifyCommandHandler completeVerifyCommandHandler;
    private final ReturnDiscCommandHandler returnDiscCommandHandler;
    
    /**
     * 监听刻录任务创建事件，自动开始任务
     */
    @Subscribe
    public void handleBurnTaskCreated(BurnTaskCreatedEvent event) {
        log.info("监听到刻录任务创建事件，任务ID: {}", event.taskId());
        
        // 自动开始刻录任务
        StartBurnTaskCommand command = new StartBurnTaskCommand(event.taskId());
        startBurnTaskCommandHandler.handle(command);
    }
    
    /**
     * 监听刻录任务开始事件，自动执行移盘
     */
    @Subscribe
    public void handleBurnTaskStarted(BurnTaskStartedEvent event) {
        log.info("监听到刻录任务开始事件，任务ID: {}，开始移盘", event.taskId());
        
        // 模拟移盘操作延迟
        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        // 自动执行移盘
        MoveDiscCommand command = new MoveDiscCommand(event.taskId());
        moveDiscCommandHandler.handle(command);
    }
    
    /**
     * 监听移盘完成事件，自动开始刻录
     */
    @Subscribe
    public void handleDiscMoved(DiscMovedEvent event) {
        log.info("监听到移盘完成事件，任务ID: {}，开始刻录", event.taskId());
        
        // 模拟刻录准备延迟
        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        // 自动开始刻录
        StartBurnCommand command = new StartBurnCommand(event.taskId());
        startBurnCommandHandler.handle(command);
    }
    
    /**
     * 监听刻录开始事件，模拟刻录过程并自动完成
     */
    @Subscribe
    public void handleBurnStarted(BurnStartedEvent event) {
        log.info("监听到刻录开始事件，任务ID: {}，模拟刻录过程", event.taskId());
        
        // 模拟刻录过程延迟
        try {
            Thread.sleep(3000); // 模拟3秒刻录时间
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        // 自动完成刻录
        CompleteBurnCommand command = new CompleteBurnCommand(event.taskId());
        completeBurnCommandHandler.handle(command);
    }
    
    /**
     * 监听刻录完成事件，自动开始校验
     */
    @Subscribe
    public void handleBurnCompleted(BurnCompletedEvent event) {
        log.info("监听到刻录完成事件，任务ID: {}，开始校验", event.taskId());
        
        // 模拟校验过程延迟
        try {
            Thread.sleep(2000); // 模拟2秒校验时间
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        // 自动完成校验
        CompleteVerifyCommand command = new CompleteVerifyCommand(event.taskId());
        completeVerifyCommandHandler.handle(command);
    }
    
    /**
     * 监听校验完成事件，自动还盘
     */
    @Subscribe
    public void handleVerifyCompleted(VerifyCompletedEvent event) {
        log.info("监听到校验完成事件，任务ID: {}，开始还盘", event.taskId());
        
        // 模拟还盘操作延迟
        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        // 自动还盘
        ReturnDiscCommand command = new ReturnDiscCommand(event.taskId());
        returnDiscCommandHandler.handle(command);
    }
    
    /**
     * 监听还盘完成事件，任务结束
     */
    @Subscribe
    public void handleDiscReturned(DiscReturnedEvent event) {
        log.info("监听到还盘完成事件，任务ID: {}，刻录任务完成", event.taskId());
    }
    
    /**
     * 监听任务失败事件
     */
    @Subscribe
    public void handleBurnTaskFailed(BurnTaskFailedEvent event) {
        log.error("监听到刻录任务失败事件，任务ID: {}，失败原因: {}", event.taskId(), event.reason());
    }
}