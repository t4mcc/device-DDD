package org.dxy.application.process;

import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.handler.CommandDispatcher;
import org.dxy.domain.command.transport.ExecuteTransportCommand;
import org.dxy.domain.event.transport.TransportJobCompletedEvent;
import org.dxy.domain.event.transport.TransportJobCreatedEvent;
import org.dxy.domain.event.transport.TransportJobFailedEvent;
import org.dxy.domain.event.transport.TransportJobStartedEvent;
import org.springframework.stereotype.Component;

/**
 * 运输任务管理器（Process Manager）。
 *
 * <p>监听 TransportJob 领域事件，路由物理执行命令：
 * StartedEvent → ExecuteTransportCommand</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TransportJobManager {

    private final CommandDispatcher dispatcher;

    @Subscribe
    public void on(TransportJobCreatedEvent event) {
        log.info("[TransportJobManager] 任务已创建 | jobId={}, jobType={}, source={}, target={}",
                event.jobId().value(), event.jobType(),
                event.source().getType(), event.target() != null ? event.target().getType() : "null");
    }

    @Subscribe
    public void on(TransportJobStartedEvent event) {
        log.info("[TransportJobManager] 过程开始 | jobId={}, jobType={}, source={}, target={}",
                event.jobId().value(), event.jobType(),
                event.source().getType(), event.target().getType());

        dispatcher.dispatch(ExecuteTransportCommand.builder()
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

            dispatcher.dispatch(ExecuteTransportCommand.builder()
                    .jobId(event.jobId())
                    .jobType(event.jobType())
                    .discId(event.discId())
                    .source(event.source())
                    .target(event.target())
                    .build());
        } else {
            log.error("[TransportJobManager] 任务失败，已达最大重试次数 | jobId={}, jobType={}, retryCount={}, error={}",
                    event.jobId().value(), event.jobType(), event.retryCount(), event.errorMessage());
        }
    }
}
