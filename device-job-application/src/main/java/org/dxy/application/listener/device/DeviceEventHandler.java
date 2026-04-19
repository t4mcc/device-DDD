package org.dxy.application.listener.device;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.aggregate.BurnProcessAggregate;
import org.dxy.domain.model.vo.ProcessId;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.port.BurnProcessRepository;
import org.dxy.type.event.device.*;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * @ description: 设备事件处理器 - 将设备事件转换为领域操作
 * @ author: dxy
 * @ createTime: 2026/3/17
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DeviceEventHandler {
    
    private final BurnProcessRepository processRepository;
    
    /**
     * 处理移盘成功事件
     */
    @EventListener
    public void handle(DiscMoveSucceeded event) {
        log.info("收到设备移盘成功事件，流程ID: {}", event.processId());
        
        try {
            ProcessId processId = ProcessId.of(event.processId());
            BurnProcessAggregate process = processRepository.findById(processId);
            
            if (process != null) {
                // 调用领域方法
                process.onMoveCompleted();
                processRepository.save(process);
                
                log.info("移盘完成处理成功，流程ID: {}", event.processId());
            } else {
                log.warn("未找到对应的流程，流程ID: {}", event.processId());
            }
        } catch (Exception e) {
            log.error("处理移盘成功事件失败，流程ID: {}", event.processId(), e);
        }
    }
    
    /**
     * 处理移盘失败事件
     */
    @EventListener
    public void handle(DiscMoveFailed event) {
        log.error("收到设备移盘失败事件，流程ID: {}，错误: {}", event.processId(), event.errorMessage());
        
        try {
            ProcessId processId = ProcessId.of(event.processId());
            BurnProcessAggregate process = processRepository.findById(processId);
            
            if (process != null) {
                // 调用领域方法标记失败
                process.fail("移盘失败: " + event.errorMessage());
                processRepository.save(process);
                
                log.info("移盘失败处理完成，流程ID: {}", event.processId());
            }
        } catch (Exception e) {
            log.error("处理移盘失败事件失败，流程ID: {}", event.processId(), e);
        }
    }
    
    /**
     * 处理刻录成功事件
     */
    @EventListener
    public void handle(BurnSucceeded event) {
        log.info("收到设备刻录成功事件，流程ID: {}，任务ID: {}", event.processId(), event.taskId());
        
        try {
            ProcessId processId = ProcessId.of(event.processId());
            TaskId taskId = new TaskId(event.taskId());
            BurnProcessAggregate process = processRepository.findById(processId);
            
            if (process != null) {
                // 调用领域方法
                process.onBurnTaskCompleted(taskId);
                processRepository.save(process);
                
                log.info("刻录完成处理成功，流程ID: {}，任务ID: {}", event.processId(), event.taskId());
            }
        } catch (Exception e) {
            log.error("处理刻录成功事件失败，流程ID: {}", event.processId(), e);
        }
    }
    
    /**
     * 处理刻录失败事件
     */
    @EventListener
    public void handle(BurnFailed event) {
        log.error("收到设备刻录失败事件，流程ID: {}，任务ID: {}，错误: {}", 
                event.processId(), event.taskId(), event.errorMessage());
        
        try {
            ProcessId processId = ProcessId.of(event.processId());
            BurnProcessAggregate process = processRepository.findById(processId);
            
            if (process != null) {
                // 调用领域方法标记失败
                process.fail("刻录失败: " + event.errorMessage());
                processRepository.save(process);
                
                log.info("刻录失败处理完成，流程ID: {}", event.processId());
            }
        } catch (Exception e) {
            log.error("处理刻录失败事件失败，流程ID: {}", event.processId(), e);
        }
    }
    
    /**
     * 处理还盘成功事件
     */
    @EventListener
    public void handle(DiscReturnSucceeded event) {
        log.info("收到设备还盘成功事件，流程ID: {}", event.processId());
        
        try {
            ProcessId processId = ProcessId.of(event.processId());
            BurnProcessAggregate process = processRepository.findById(processId);
            
            if (process != null) {
                // 调用领域方法
                process.onReturnCompleted();
                processRepository.save(process);
                
                log.info("还盘完成处理成功，流程ID: {}", event.processId());
            }
        } catch (Exception e) {
            log.error("处理还盘成功事件失败，流程ID: {}", event.processId(), e);
        }
    }
    
    /**
     * 处理还盘失败事件
     */
    @EventListener
    public void handle(DiscReturnFailed event) {
        log.error("收到设备还盘失败事件，流程ID: {}，错误: {}", event.processId(), event.errorMessage());
        
        try {
            ProcessId processId = ProcessId.of(event.processId());
            BurnProcessAggregate process = processRepository.findById(processId);
            
            if (process != null) {
                // 调用领域方法标记失败
                process.fail("还盘失败: " + event.errorMessage());
                processRepository.save(process);
                
                log.info("还盘失败处理完成，流程ID: {}", event.processId());
            }
        } catch (Exception e) {
            log.error("处理还盘失败事件失败，流程ID: {}", event.processId(), e);
        }
    }
}