package org.dxy.application.saga;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.handler.CommandDispatcher;
import org.dxy.application.port.DeviceExecutionPort;
import org.dxy.domain.command.burn.*;
import org.dxy.domain.event.burn.*;
import org.dxy.type.constant.TaskType;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * 统一任务 Saga
 * 负责监听领域事件并按任务类型驱动不同流程
 *
 * 流程映射:
 *   刻录任务: 移盘 → 刻录 → 还盘
 *   回迁任务: 移盘 → 刻录 → 回迁 → 还盘
 *   清理任务: 清理操作
 *   综合任务: 移盘 → 刻录 → 还盘 (逐盘执行)
 *
 * 通过 {@link DeviceExecutionPort} 触发物理设备操作，不依赖具体基础设施
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BurnTaskSaga {

    private final CommandDispatcher dispatcher;
    private final DeviceExecutionPort deviceExecution;

    // ==================== 创建任务 ====================

    @EventListener
    public void on(TaskCreatedEvent event) {
        log.info("[Saga] 任务创建，类型={} | event={}", event.taskType(), event);
        dispatcher.dispatch(ResourcesAllocatedCommand.builder()
                .taskId(event.taskId())
                .build());
    }

    /** 兼容旧版 BurnTaskCreatedEvent */
    @EventListener
    public void on(BurnTaskCreatedEvent event) {
        log.info("[Saga] 收到旧版刻录任务创建事件 | event={}", event);
        dispatcher.dispatch(ResourcesAllocatedCommand.builder()
                .taskId(event.taskId())
                .build());
    }

    // ==================== 资源分配 ====================

    @EventListener
    public void on(ResourcesAllocatedEvent event) {
        log.info("[Saga] 资源分配完成，类型={} | event={}", event.taskType(), event);
        switch (event.taskType()) {
            case CLEANUP:
                dispatcher.dispatch(CleanStartedCommand.builder()
                        .taskId(event.taskId())
                        .discId(event.discId())
                        .driveId(event.driveId())
                        .build());
                break;
            default:
                dispatcher.dispatch(DiscMoveStartedCommand.builder()
                        .taskId(event.taskId())
                        .discId(event.discId())
                        .driveId(event.driveId())
                        .build());
        }
    }

    // ==================== 移盘 ====================

    @EventListener
    public void on(DiscMoveStartedEvent event) {
        log.info("[Saga] 移盘 | event={}", event);
        deviceExecution.moveDisc(event.taskId(), event.discId(), event.driveId());
    }

    @EventListener
    public void on(DiscMoveSucceededEvent event) {
        log.info("[Saga] 移盘成功，类型={} | event={}", event.taskType(), event);
        dispatcher.dispatch(BurnStartedCommand.builder()
                .taskId(event.taskId())
                .discId(event.discId())
                .driveId(event.driveId())
                .build());
    }

    @EventListener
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

    @EventListener
    public void on(BurnStartedEvent event) {
        log.info("[Saga] 刻录 | event={}", event);
        deviceExecution.burn(event.taskId(), event.discId(), event.driveId());
    }

    @EventListener
    public void on(BurnSucceededEvent event) {
        log.info("[Saga] 刻录成功，类型={} | event={}", event.taskType(), event);
        switch (event.taskType()) {
            case MIGRATE:
                dispatcher.dispatch(MigrateStartedCommand.builder()
                        .taskId(event.taskId())
                        .discId(event.discId())
                        .driveId(event.driveId())
                        .build());
                break;
            default:
                dispatcher.dispatch(DiscReturnStartedCommand.builder()
                        .taskId(event.taskId())
                        .discId(event.discId())
                        .driveId(event.driveId())
                        .build());
        }
    }

    @EventListener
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

    @EventListener
    public void on(MigrateStartedEvent event) {
        log.info("[Saga] 回迁 | event={}", event);
        // TODO: 回迁物理操作 - ExecuteMigrateCommand
    }

    @EventListener
    public void on(MigrateSucceededEvent event) {
        log.info("[Saga] 回迁成功，准备还盘 | event={}", event);
        dispatcher.dispatch(DiscReturnStartedCommand.builder()
                .taskId(event.taskId())
                .discId(event.discId())
                .driveId(event.driveId())
                .build());
    }

    @EventListener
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

    @EventListener
    public void on(CleanStartedEvent event) {
        log.info("[Saga] 清理 | event={}", event);
        // TODO: 清理物理操作 - ExecuteCleanCommand
    }

    @EventListener
    public void on(CleanSucceededEvent event) {
        log.info("[Saga] 清理完成 | event={}", event);
    }

    @EventListener
    public void on(CleanFailedEvent event) {
        log.error("[Saga] 清理失败 | event={}", event);
    }

    // ==================== 还盘 ====================

    @EventListener
    public void on(DiscReturnStartedEvent event) {
        log.info("[Saga] 还盘 | event={}", event);
        deviceExecution.returnDisc(event.taskId(), event.discId(), event.driveId());
    }

    @EventListener
    public void on(DiscReturnSucceededEvent event) {
        log.info("[Saga] 还盘成功，任务完成 | event={}", event);
    }

    @EventListener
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
}
