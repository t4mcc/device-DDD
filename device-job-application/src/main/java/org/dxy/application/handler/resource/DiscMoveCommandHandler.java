package org.dxy.application.handler.resource;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.handler.CommandHandler;
import org.dxy.domain.command.resource.DiscMoveCommand;
import org.dxy.domain.event.resource.DiscMovedEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

/**
 * @ description: 移盘命令处理器
 * @ author: dxy
 * @ createTime: 2026/2/23 11:24
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DiscMoveCommandHandler implements CommandHandler<DiscMoveCommand> {

    private final ApplicationEventPublisher eventPublisher;

    @Override
    public void handle(DiscMoveCommand command) {
        log.info("处理移盘命令: discId={}, driveId={}", 
                command.discId().value(), command.driveId().value());
        
        try {
            // 模拟移盘操作
            simulateMoveDisc(command.discId(), command.driveId());
            
            // 发布移盘完成事件
            DiscMovedEvent event = new DiscMovedEvent(command.discId(), command.driveId());
            eventPublisher.publishEvent(event);
            
            log.info("移盘成功，发布事件: {}", event);
            
        } catch (Exception e) {
            log.error("移盘失败: discId={}, driveId={}, error={}", 
                    command.discId().value(), command.driveId().value(), e.getMessage());
            // 这里可以发布移盘失败事件
        }
    }

    /**
     * 模拟移盘操作
     */
    private void simulateMoveDisc(org.dxy.domain.model.vo.DiscId discId, org.dxy.domain.model.vo.DriveId driveId) {
        log.info("执行移盘操作: 将光盘 {} 移动到光驱 {}", discId.value(), driveId.value());
        
        // 模拟操作耗时
        try {
            Thread.sleep(500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
