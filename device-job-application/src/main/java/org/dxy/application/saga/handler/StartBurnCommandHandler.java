//package org.dxy.application.saga.handler;
//
//import com.google.common.eventbus.Subscribe;
//import lombok.RequiredArgsConstructor;
//import lombok.extern.slf4j.Slf4j;
//import org.dxy.api.po.SagaPO;
//import org.dxy.application.saga.command.StartBurnCommand;
//import org.dxy.domain.event.resource.BurnFailedEvent;
//import org.dxy.domain.event.resource.BurnSucceededEvent;
//import org.dxy.domain.model.vo.id.DiscId;
//import org.dxy.domain.model.vo.id.DriveId;
//import org.dxy.infrastructure.dao.service.SagaService;
//import org.springframework.context.ApplicationEventPublisher;
//import org.springframework.stereotype.Service;
//
///**
// * @ description: 刻录命令处理器
// * @ author: dxy
// * @ createTime: 2026/2/23 21:43
// */
//@Slf4j
//@Service
//@RequiredArgsConstructor
//public class StartBurnCommandHandler {
//
//    private final SagaService sagaService;
//    private final ApplicationEventPublisher eventPublisher;
//
//    @Subscribe
//    public void handle(StartBurnCommand command) {
//        log.info("处理刻录命令: sagaId={}, discId={}, driveId={}",
//                command.sagaId(), command.discId().value(), command.driveId().value());
//
//        Long sagaId = command.sagaId();
//        DiscId discId = command.discId();
//        DriveId driveId = command.driveId();
//
//        // 幂等检查
//        SagaPO state = sagaService.getById(sagaId);
////        if (state != null && state.isBurned()) {
////            log.warn("Saga状态已标记为burned，跳过: sagaId={}", sagaId);
////            return;
////        }
//
//        try {
//            // 执行刻录逻辑
//            boolean success = simulateBurnDisc(discId, driveId);
//
//            if (success) {
//                // 发布刻录成功事件
//                BurnSucceededEvent event = new BurnSucceededEvent(sagaId, discId, driveId);
//                eventPublisher.publishEvent(event);
//                log.info("刻录成功，发布事件: {}", event);
//            } else {
//                // 发布刻录失败事件
//                BurnFailedEvent event = new BurnFailedEvent(sagaId, discId, driveId, "刻录操作失败");
//                eventPublisher.publishEvent(event);
//                log.error("刻录失败，发布事件: {}", event);
//            }
//
//        } catch (Exception e) {
//            log.error("刻录过程异常: sagaId={}, error={}", sagaId, e.getMessage());
//            // 发布刻录失败事件
//            BurnFailedEvent event = new BurnFailedEvent(sagaId, discId, driveId, e.getMessage());
//            eventPublisher.publishEvent(event);
//        }
//    }
//
//    /**
//     * 模拟刻录操作
//     */
//    private boolean simulateBurnDisc(DiscId discId, DriveId driveId) {
//        log.info("执行刻录操作: 在光驱 {} 中刻录光盘 {}", driveId.value(), discId.value());
//
//        try {
//            // 模拟刻录耗时
//            Thread.sleep(2000);
//
//            // 模拟90%成功率
//            return Math.random() > 0.1;
//
//        } catch (InterruptedException e) {
//            Thread.currentThread().interrupt();
//            return false;
//        }
//    }
//}