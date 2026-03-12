package org.dxy.application.handler.resource;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.handler.CommandHandler;
import org.dxy.domain.command.resource.DiscMoveCommand;
import org.dxy.domain.event.resource.DiscMovedEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.service.DiscMoveDomainService;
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
    private final DiscMoveDomainService discMoveDomainService;
    @Override
    public void handle(DiscMoveCommand command) {
        log.info("处理移盘命令: command：{}", command.toString());
        
        try {

            // 模拟移盘操作
            discMoveDomainService.moveDiscToDrive(command.discId(), command.driveId());
            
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


}
