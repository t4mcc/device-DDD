package org.dxy.application.process;

import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.handler.CommandDispatcher;
import org.dxy.domain.command.move.MoveDiscCommand;
import org.dxy.domain.event.move.MoveMovedEvent;
import org.dxy.domain.event.move.MoveResourcesAllocatedEvent;
import org.springframework.stereotype.Component;

/**
 * 移动操作管理器（Process Manager）。
 *
 * <p>单步操作：资源已分配 → 移盘 → 完成。</p>
 *
 * <pre>
 * 资源已分配 → 移盘 → 流程结束
 * </pre>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MoveManager {

    private final CommandDispatcher dispatcher;

    /**
     * 资源已分配 → 派发移盘
     */
    @Subscribe
    public void on(MoveResourcesAllocatedEvent event) {
        log.info("[MoveManager] 资源已分配 | moveId={}, discId={}, driveId={}",
                event.moveId().value(), event.discId().value(), event.driveId().value());

        dispatcher.dispatch(MoveDiscCommand.builder()
                .moveId(event.moveId())
                .discId(event.discId())
                .driveId(event.driveId())
                .build());
    }

    /**
     * 移盘已完成 → 流程结束
     */
    @Subscribe
    public void on(MoveMovedEvent event) {
        log.info("[MoveManager] 移盘已完成，流程结束 | moveId={}", event.moveId().value());
    }
}
