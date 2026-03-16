package org.dxy.application.saga;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.api.po.SagaPO;
import org.dxy.application.handler.resource.DiscMoveCommandHandler;
import org.dxy.application.saga.command.ReturnDiscCommand;
import org.dxy.application.saga.command.StartBurnCommand;
//import org.dxy.application.saga.handler.ReturnDiscCommandHandler;
//import org.dxy.application.saga.handler.StartBurnCommandHandler;
import org.dxy.domain.command.resource.DiscMoveCommand;
import org.dxy.domain.event.resource.BurnFailedEvent;
import org.dxy.domain.event.resource.BurnSucceededEvent;
import org.dxy.domain.event.resource.DiscMovedEvent;
import org.dxy.domain.event.resource.DiscReturnedEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.port.IdGenerator;
import org.dxy.infrastructure.dao.service.SagaService;
import org.dxy.type.constant.BurnSagaStep;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

/**
 * @ description: 刻录任务saga控制 - 完整的三步流程：移盘 → 刻录 → 还盘
 * @ author: dxy
 * @ createTime: 2026/2/8 11:37
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BurnTaskSaga {
    
    private final IdGenerator idGenerator;
    private final EventBus eventBus;
    private final SagaService sagaService;
    private final DiscMoveCommandHandler discMoveCommandHandler;
//    private final StartBurnCommandHandler startBurnCommandHandler;
//    private final ReturnDiscCommandHandler returnDiscCommandHandler;

    /**
     * 启动刻录任务Saga
     * @param discId 光盘ID
     * @param driveId 光驱ID
     */
    public void start(Long discId, Long driveId) {
        log.info("启动刻录任务Saga: discId={}, driveId={}", discId, driveId);
        
        // ① 生成 sagaId
        Long sagaId = idGenerator.generateId();
        Long taskId = idGenerator.generateId();
        // ② 创建初始状态
        SagaPO sagaPO = sagaService.initBurnSaga(sagaId, taskId);
        sagaService.save(sagaPO);

        // ③ 发送第一步命令：移盘
        DiscMoveCommand command = DiscMoveCommand.builder()
                .discId(DiscId.of(discId))
                .driveId(DriveId.of(driveId))
                .build();
        // TODO 后续可以改造为异步发布命令
//        eventBus.post(command);
        discMoveCommandHandler.handle(command);
        log.info("Saga已启动，等待移盘完成: sagaId={}", sagaId);
    }

    /**
     * 监听移盘完成事件，触发刻录
     */
    @EventListener
    public void on(DiscMovedEvent event) {
        log.info("收到移盘完成事件: {}", event);
        
        // 查找对应的 saga
        SagaPO sagaPO = sagaService.findSagaByTaskId(event.discId().value());
        if (sagaPO == null) {
            log.warn("未找到对应的Saga状态: discId={}", event.discId().value());
            return;
        }

        sagaPO.setCurrentStep(BurnSagaStep.MOVE_DISC.getCode());

        sagaService.updateById(sagaPO);
        
        // 发送第二步命令：开始刻录
        StartBurnCommand burnCommand = StartBurnCommand.builder()
                .discId(event.discId())
                .driveId(event.driveId())
                .build();
                
        eventBus.post(burnCommand);
        log.info("已发送刻录命令: {}", burnCommand);
    }

    /**
     * 监听刻录成功事件，触发还盘
     */
    @EventListener
    public void on(BurnSucceededEvent event) {
        log.info("收到刻录成功事件: {}", event);

        SagaPO sagaPO = sagaService.findSagaByTaskId(event.discId().value());
        if (sagaPO == null) {
            log.warn("未找到对应的Saga状态: sagaId={}", event.sagaId());
            return;
        }

        sagaPO.setCurrentStep(BurnSagaStep.BURN_DISC.getCode());

        sagaService.updateById(sagaPO);


        // 发送第三步命令：还盘
        ReturnDiscCommand returnCommand = ReturnDiscCommand.builder()
                .discId(event.discId())
                .driveId(event.driveId())
                .build();
                
        eventBus.post(returnCommand);
        log.info("已发送还盘命令: {}", returnCommand);
    }

    /**
     * 监听还盘完成事件，结束Saga
     */
    @EventListener
    public void on(DiscReturnedEvent event) {
        log.info("收到还盘完成事件: {}", event);

        SagaPO sagaPO = sagaService.findSagaByTaskId(event.discId().value());
        if (sagaPO == null) {
            log.warn("未找到对应的Saga状态: sagaId={}", event.sagaId());
            return;
        }

        sagaPO.setCurrentStep(BurnSagaStep.RETURN_DISC.getCode());
        sagaService.updateById(sagaPO);
    }

    /**
     * 监听刻录失败事件，执行补偿逻辑
     */
    @EventListener
    public void on(BurnFailedEvent event) {
        log.error("收到刻录失败事件: {}", event);

        SagaPO sagaPO = sagaService.findSagaByTaskId(event.discId().value());
        if (sagaPO == null) {
            log.warn("未找到对应的Saga状态: sagaId={}", event.sagaId());
            return;
        }
        
        // 执行补偿逻辑：逆序回滚
        ReturnDiscCommand compensateCommand = ReturnDiscCommand.builder()
                .discId(event.discId())
                .driveId(event.driveId())
                .build();
        eventBus.post(compensateCommand);
        
        // 标记Saga失败并清理
        log.info("Saga执行失败，清理状态: sagaId={}", event.sagaId());
//        sagaService.deleteBySagaId(event.sagaId());
        
        // 可以在这里发布任务失败事件
        // TaskFailedEvent failedEvent = new TaskFailedEvent(event.sagaId(), event.errorMessage());
        // eventPublisher.publishEvent(failedEvent);
    }
}