package org.dxy.application.saga;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.handler.CommandDispatcher;
import org.dxy.domain.command.burn.*;
import org.dxy.domain.event.burn.*;
import org.dxy.type.command.device.*;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * 刻录任务 Saga
 * 负责监听领域事件并驱动整个刻录流程（移盘 → 刻录 → 还盘）
 * 只做流程编排，不处理业务逻辑
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BurnTaskSaga {

    /**
     * 命令分发器：用于驱动领域模型流程流转
     */
    private final CommandDispatcher dispatcher;

    /**
     * 事件总线：用于触发底层执行（如设备操作：移盘/刻录/还盘）
     */
    private final EventBus eventBus;

    // ==================== 创建任务 ====================

    @EventListener
    public void on(BurnTaskCreatedEvent event) {

        log.info("[Saga] 收到刻录任务创建事件，流程启动 | event={}", event);

        dispatcher.dispatch(ResourcesAllocatedCommand.builder()
                .taskId(event.taskId())
                .build());
    }

    // ==================== 资源分配 ====================

    @EventListener
    public void on(ResourcesAllocatedEvent event) {

        log.info("[Saga] 资源分配完成，准备启动刻录流程 | event={}", event);

        dispatcher.dispatch(BurnStartedCommand.builder()
                .taskId(event.taskId())
                .discId(event.discId())
                .driveId(event.driveId())
                .build());
    }

    // ==================== 移盘 ====================

    @EventListener
    public void on(DiscMoveStartedEvent event) {

        log.info("[Saga] 开始执行移盘操作 | event={}", event);

        eventBus.post(new ExecuteDiscMoveCommand(
                event.taskId().getValue(),
                event.driveId().getValue(),
                event.discId().getValue()
        ));
    }

    @EventListener
    public void on(DiscMoveSucceededEvent event) {

        log.info("[Saga] 移盘成功，进入刻录阶段 | event={}", event);

        dispatcher.dispatch(BurnStartedCommand.builder()
                .taskId(event.taskId())
                .discId(event.discId())
                .driveId(event.driveId())
                .build());
    }

    @EventListener
    public void on(DiscMoveFailedEvent event) {

        log.error("[Saga] 移盘失败，任务终止 | event={}", event);

        dispatcher.dispatch(BurnFailedCommand.builder()
                .taskId(event.taskId())
                .errorReason(event.errorReason())
                .build());
    }

    // ==================== 刻录 ====================

    @EventListener
    public void on(BurnStartedEvent event) {

        log.info("[Saga] 开始刻录数据 | event={}", event);

        eventBus.post(ExecuteBurnCommand.builder()
                .taskId( event.taskId().getValue())
                .discId(event.discId().getValue())
                .driveId(event.driveId().getValue())
                .build()

        );
    }

    @EventListener
    public void on(BurnSucceededEvent event) {

        log.info("[Saga] 刻录完成，准备执行还盘操作 | event={}", event);

        dispatcher.dispatch(
                DiscReturnStartedCommand.builder()
                        .taskId(event.taskId())
                        .discId(event.discId())
                        .driveId(event.driveId())
                        .build());
    }

    @EventListener
    public void on(BurnFailedEvent event) {

        log.error("[Saga] 刻录失败，任务终止 | event={}", event);

        dispatcher.dispatch(
                BurnFailedCommand.builder()
                        .taskId(event.taskId())
                        .errorReason(event.errorReason())
                        .build());
    }

    // ==================== 还盘 ====================

    @EventListener
    public void on(DiscReturnStartedEvent event) {

        log.info("[Saga] 开始执行还盘操作 | event={}", event);

        eventBus.post(ExecuteDiscReturnCommand.builder()
                .taskId(event.taskId().getValue())
                .driveId(event.driveId().getValue())
                .discId(event.discId().getValue())
                .build());
    }

    @EventListener
    public void on(DiscReturnSucceededEvent event) {

        log.info("[Saga] 还盘成功，刻录任务全部完成 | event={}", event);

        dispatcher.dispatch(BurnSucceededCommand.builder()
                .taskId(event.taskId())
                .build());
    }

    @EventListener
    public void on(DiscReturnFailedEvent event) {

        log.error("[Saga] 还盘失败，任务终止 | event={}", event);

        dispatcher.dispatch(BurnFailedCommand.builder()
                .taskId(event.taskId())
                .errorReason(event.errorReason())
                .build());
    }
}