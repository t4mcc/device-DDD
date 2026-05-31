package org.dxy.application.saga;

import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.handler.CommandDispatcher;
import org.dxy.application.port.DeviceExecution;
import org.dxy.application.strategy.TaskFlowStrategy;
import org.dxy.domain.command.Command;
import org.dxy.domain.command.burn.*;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.event.burn.*;
import org.dxy.type.constant.TaskType;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class TaskSaga {

    private final CommandDispatcher dispatcher;
    private final DeviceExecution deviceExecution;
    private final TaskFlowStrategy flowStrategy;

    // ==================== 创建任务 ====================

    @Subscribe
    public void on(TaskCreatedEvent event) {
        log.info("[Saga] 任务创建，类型={} | event={}", event.taskType(), event);
        if (event.taskType() == TaskType.DEVICE_CONFIG) {
            return;
        }
        dispatcher.dispatch(ResourcesAllocatedCommand.builder()
                .taskId(event.taskId())
                .build());
    }


    // ==================== 资源分配 ====================

    @Subscribe
    public void on(ResourcesAllocatedEvent event) {
        log.info("[Saga] 资源分配完成，类型={} | event={}", event.taskType(), event);
        dispatchNext(event);
    }

    // ==================== 移盘 ====================

    @Subscribe
    public void on(DiscMoveStartedEvent event) {
        log.info("[Saga] 移盘 | event={}", event);
        deviceExecution.moveDisc(event.taskId(), event.taskType(), event.discId(), event.driveId());
    }

    @Subscribe
    public void on(DiscMoveSucceededEvent event) {
        log.info("[Saga] 移盘成功，类型={} | event={}", event.taskType(), event);
        dispatchNext(event);
    }

    @Subscribe
    public void on(DiscMoveFailedEvent event) {
        log.error("[Saga] 移盘失败 | event={}", event);
        dispatcher.dispatch(BurnFailedCommand.builder()
                .taskId(event.taskId())
                .discId(event.discId())
                .driveId(event.driveId())
                .errorCode(event.errorCode())
                .errorReason(event.errorReason())
                .build());
    }

    // ==================== 刻录 ====================

    @Subscribe
    public void on(BurnStartedEvent event) {
        log.info("[Saga] 刻录 | event={}", event);
        deviceExecution.burn(event.taskId(), event.taskType(), event.discId(), event.driveId());
    }

    @Subscribe
    public void on(BurnSucceededEvent event) {
        log.info("[Saga] 刻录成功，类型={} | event={}", event.taskType(), event);
        dispatchNext(event);
    }

    @Subscribe
    public void on(BurnFailedEvent event) {
        log.error("[Saga] 刻录失败 | event={}", event);
        dispatcher.dispatch(BurnFailedCommand.builder()
                .taskId(event.taskId())
                .discId(event.discId())
                .driveId(event.driveId())
                .errorCode(event.errorCode())
                .errorReason(event.errorReason())
                .build());
    }

    // ==================== 回迁 ====================

    @Subscribe
    public void on(MigrateStartedEvent event) {
        log.info("[Saga] 回迁 | event={}", event);
    }

    @Subscribe
    public void on(MigrateSucceededEvent event) {
        log.info("[Saga] 回迁成功，准备还盘 | event={}", event);
        dispatchNext(event);
    }

    @Subscribe
    public void on(MigrateFailedEvent event) {
        log.error("[Saga] 回迁失败 | event={}", event);
        dispatcher.dispatch(BurnFailedCommand.builder()
                .taskId(event.taskId())
                .discId(event.discId())
                .driveId(event.driveId())
                .errorCode(event.errorCode())
                .errorReason(event.errorReason())
                .build());
    }

    // ==================== 清理 ====================

    @Subscribe
    public void on(CleanStartedEvent event) {
        log.info("[Saga] 清理 | event={}", event);
    }

    @Subscribe
    public void on(CleanSucceededEvent event) {
        log.info("[Saga] 清理完成 | event={}", event);
    }

    @Subscribe
    public void on(CleanFailedEvent event) {
        log.error("[Saga] 清理失败 | event={}", event);
    }

    // ==================== 还盘 ====================

    @Subscribe
    public void on(DiscReturnStartedEvent event) {
        log.info("[Saga] 还盘 | event={}", event);
        deviceExecution.returnDisc(event.taskId(), event.taskType(), event.discId(), event.driveId());
    }

    @Subscribe
    public void on(DiscReturnSucceededEvent event) {
        log.info("[Saga] 还盘成功，任务完成 | event={}", event);
    }

    @Subscribe
    public void on(DiscReturnFailedEvent event) {
        log.error("[Saga] 还盘失败 | event={}", event);
        dispatcher.dispatch(BurnFailedCommand.builder()
                .taskId(event.taskId())
                .discId(event.discId())
                .driveId(event.driveId())
                .errorCode(event.errorCode())
                .errorReason(event.errorReason())
                .build());
    }

    private void dispatchNext(DomainEvent event) {
        Command cmd = flowStrategy.nextStep(event);
        if (cmd != null) {
            dispatcher.dispatch(cmd);
        }
    }
}
