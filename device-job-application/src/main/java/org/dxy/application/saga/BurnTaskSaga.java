package org.dxy.application.saga;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import org.dxy.application.handler.resource.DiscMoveCommandHandler;
import org.dxy.domain.command.resource.DiscMoveCommand;
import org.dxy.domain.model.vo.DiscId;
import org.dxy.domain.model.vo.DriveId;
import org.dxy.domain.port.IdGenerator;
import org.dxy.infrastructure.persistent.service.SagaStateService;
import org.springframework.stereotype.Service;

/**
 * @ description: 刻录任务saga控制
 * @ author: dxy
 * @ createTime: 2026/2/8 11:37
 */
@Service
@RequiredArgsConstructor
public class BurnTaskSaga {
    private final IdGenerator idGenerator;
    private final EventBus eventBus;
//    private final SagaStatePort sagaStatePort;
    private final SagaStateService sagaStateService;
    private final DiscMoveCommandHandler discMoveCommandHandler;



    // 启动Saga（可从外部调用，或监听初始事件）
    public void startSaga(Long discId,Long driveId) {
        // ① 生成 sagaId
        Long sagaId = idGenerator.generateId();

        // ② 用工厂方法创建初始状态
        BurnTaskSagaState state = BurnTaskSagaState.init(sagaId, discId);

//        sagaStateService.save(state);

        // ③ 发送第一条“流程命令”
        DiscMoveCommand command = new DiscMoveCommand(DiscId.of(discId), DriveId.of(driveId));

        // 直接调用命令处理器
        discMoveCommandHandler.handle(command);
    }

//    @EventListener
//    void handle(SagaEnvelope<DiscMovedEvent> envelope) {
//
//        Long sagaId = envelope.sagaId();
//        DiscMovedEvent event = envelope.payload();
//
//        BurnTaskSagaState state = stateRepository.findBySagaId(sagaId);
//
//        if (state.moved) return;
//
//        state.moved = true;
//        updateState(state);
//
//        eventBus.post(
//                new SagaEnvelope<>(
//                        sagaId,
//                        new StartBurningCommand(...)
//        )
//    );
//    }
//
//    @EventListener
//    void handle(BurnSucceededEvent event) {
//        BurnTaskSagaState state = loadState(event.getSagaId());
//        if (state.burned) return;
//
//        state.burned = true;
//        updateState(state);
//
//        // 发出开始还盘事件，由Robot聚合根处理
//        StartReturnDiscEvent returnEvent = new StartReturnDiscEvent();
//        returnEvent.setSagaId(event.getSagaId());
//        publisher.publishEvent(returnEvent);
//    }
//
//    @EventListener
//    void handle(DiscReturnedEvent event) {
//        BurnTaskSagaState state = loadState(event.getSagaId());
//        if (state.returned) return;
//
//        state.returned = true;
//        updateState(state);
//
//        // 发出任务完成事件
//        TaskCompletedEvent completedEvent = new TaskCompletedEvent();
//        completedEvent.setSagaId(event.getSagaId());
//        publisher.publishEvent(completedEvent);
//
//        // Saga结束，清理状态
//        endSaga(state);
//    }
//
//    @EventListener
//    void handle(BurnFailedEvent event) {
//        BurnTaskSagaState state = loadState(event.getSagaId());
//
//        // 补偿：逆序回滚
//        if (state.burned) {
//            // 如果已burned（但失败了），发出补偿burn事件
//        }
//        if (state.moved) {
//            CompensateMoveDiscEvent compensate = new CompensateMoveDiscEvent();
//            compensate.setSagaId(event.getSagaId());
//            publisher.publishEvent(compensate);
//        }
//
//        // 标记失败，结束Saga
//        endSaga(state);
//    }
//
//
//
//    private void updateState(BurnTaskSagaState state) {
//        stateRepository.save(state);
//    }
//
//    private void endSaga(BurnTaskSagaState state) {
//        stateRepository.delete(state);
//    }

}
