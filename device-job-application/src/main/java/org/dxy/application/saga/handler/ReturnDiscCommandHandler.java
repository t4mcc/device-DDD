//package org.dxy.application.saga.handler;
//
//import com.google.common.eventbus.Subscribe;
//import lombok.RequiredArgsConstructor;
//import lombok.extern.slf4j.Slf4j;
//import org.dxy.application.saga.command.ReturnDiscCommand;
//import org.dxy.domain.event.resource.DiscReturnedEvent;
//import org.dxy.domain.model.vo.id.DiscId;
//import org.dxy.domain.model.vo.id.DriveId;
//import org.dxy.infrastructure.dao.service.SagaService;
//import org.springframework.context.ApplicationEventPublisher;
//import org.springframework.stereotype.Service;
//
///**
// * @ description: 还盘命令处理器
// * @ author: dxy
// * @ createTime: 2026/2/27
// */
//@Slf4j
//@Service
//@RequiredArgsConstructor
//public class ReturnDiscCommandHandler {
//
//    private final SagaService sagaService;
//    private final ApplicationEventPublisher eventPublisher;
//
//    @Subscribe
//    public void handle(ReturnDiscCommand command) {
//        log.info("处理还盘命令: sagaId={}, discId={}, driveId={}",
//                command.sagaId(), command.discId().value(), command.driveId().value());
//
//        try {
//            // 模拟还盘操作
//            simulateReturnDisc(command.discId(), command.driveId());
//
//            // 发布还盘成功事件
//            DiscReturnedEvent event = new DiscReturnedEvent(
//                    command.sagaId(),
//                    command.discId(),
//                    command.driveId()
//            );
//
//            eventPublisher.publishEvent(event);
//            log.info("还盘成功，发布事件: {}", event);
//
//        } catch (Exception e) {
//            log.error("还盘失败: sagaId={}, error={}", command.sagaId(), e.getMessage());
//            // 这里可以发布还盘失败事件，触发补偿逻辑
//        }
//    }
//
//    private void simulateReturnDisc(DiscId discId, DriveId driveId) {
//        // 模拟还盘操作：机械手将光盘从光驱取出，放回盘位
//        log.info("执行还盘操作: 从光驱 {} 取出光盘 {} 并放回盘位", driveId.value(), discId.value());
//
//        // 模拟操作耗时
//        try {
//            Thread.sleep(1000);
//        } catch (InterruptedException e) {
//            Thread.currentThread().interrupt();
//        }
//    }
//}