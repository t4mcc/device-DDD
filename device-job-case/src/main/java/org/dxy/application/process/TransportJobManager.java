package org.dxy.application.process;

import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.handler.CommandDispatcher;
import org.dxy.domain.command.transport.EjectCommand;
import org.dxy.domain.command.transport.MoveToDriveCommand;
import org.dxy.domain.command.transport.ReturnToSlotCommand;
import org.dxy.domain.event.transport.TransportJobCompletedEvent;
import org.dxy.domain.event.transport.TransportJobCreatedEvent;
import org.dxy.domain.event.transport.TransportJobEjectEvent;
import org.dxy.domain.event.transport.TransportJobFailedEvent;
import org.dxy.domain.event.transport.TransportJobMoveToDriveEvent;
import org.dxy.domain.event.transport.TransportJobReturnToSlotEvent;
import org.springframework.stereotype.Component;

/**
 * 运输任务管理器（Process Manager）。
 *
 * <p>监听 TransportJob 领域事件，路由下一步物理执行命令：</p>
 * <pre>
 * 业务意图(moveToDrive/returnToSlot/eject) → 物理执行命令
 * 完成/失败 → 流程结束或重试
 * </pre>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TransportJobManager {

    private final CommandDispatcher dispatcher;

    @Subscribe
    public void on(TransportJobCreatedEvent event) {
        log.info("[TransportJobManager] 任务已创建 | jobId={}, jobType={}, source={}",
                event.jobId().value(), event.jobType(), event.source().getType());
    }

    @Subscribe
    public void on(TransportJobMoveToDriveEvent event) {
        log.info("[TransportJobManager] 搬盘到光驱 | jobId={}, driveId={}",
                event.jobId().value(), event.driveId().value());

        dispatcher.dispatch(MoveToDriveCommand.builder()
                .jobId(event.jobId())
                .jobType(event.jobType())
                .discId(event.discId())
                .source(event.source())
                .driveId(event.driveId())
                .build());
    }

    @Subscribe
    public void on(TransportJobReturnToSlotEvent event) {
        log.info("[TransportJobManager] 归还原槽位 | jobId={}, target={}",
                event.jobId().value(), event.target().getResourceId());

        dispatcher.dispatch(ReturnToSlotCommand.builder()
                .jobId(event.jobId())
                .jobType(event.jobType())
                .discId(event.discId())
                .source(event.source())
                .target(event.target())
                .build());
    }

    @Subscribe
    public void on(TransportJobEjectEvent event) {
        log.info("[TransportJobManager] 弹出光盘 | jobId={}, target={}",
                event.jobId().value(), event.target().getResourceId());

        dispatcher.dispatch(EjectCommand.builder()
                .jobId(event.jobId())
                .jobType(event.jobType())
                .discId(event.discId())
                .source(event.source())
                .target(event.target())
                .build());
    }

    @Subscribe
    public void on(TransportJobCompletedEvent event) {
        log.info("[TransportJobManager] 运输任务已完成 | jobId={}, jobType={}",
                event.jobId().value(), event.jobType());
    }

    @Subscribe
    public void on(TransportJobFailedEvent event) {
        if (event.retryable()) {
            log.warn("[TransportJobManager] 任务失败，将重试 | jobId={}, jobType={}, retryCount={}",
                    event.jobId().value(), event.jobType(), event.retryCount());

            switch (event.jobType()) {
                case "MOVE_TO_DRIVE" -> dispatcher.dispatch(MoveToDriveCommand.builder()
                        .jobId(event.jobId())
                        .jobType(event.jobType())
                        .discId(event.discId())
                        .source(event.source())
                        .driveId(new org.dxy.domain.model.vo.id.DriveId(event.target().getResourceId()))
                        .build());
                case "RETURN_TO_SLOT" -> dispatcher.dispatch(ReturnToSlotCommand.builder()
                        .jobId(event.jobId())
                        .jobType(event.jobType())
                        .discId(event.discId())
                        .source(event.source())
                        .target(event.target())
                        .build());
                case "EJECT", "MOVE_TO_DRAWER", "MOVE_TO_DRAWER_SIMPLE" -> dispatcher.dispatch(EjectCommand.builder()
                        .jobId(event.jobId())
                        .jobType(event.jobType())
                        .discId(event.discId())
                        .source(event.source())
                        .target(event.target())
                        .build());
                default -> log.warn("[TransportJobManager] 未知 jobType，无法重试 | jobType={}", event.jobType());
            }
        } else {
            log.error("[TransportJobManager] 任务失败，已达最大重试次数 | jobId={}, jobType={}, retryCount={}, error={}",
                    event.jobId().value(), event.jobType(), event.retryCount(), event.errorMessage());
        }
    }
}
