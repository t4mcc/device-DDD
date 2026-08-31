package org.dxy.application.process;

import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.handler.CommandDispatcher;
import org.dxy.domain.command.burn.BurnDiscCommand;
import org.dxy.domain.command.burn.MoveDiscCommand;
import org.dxy.domain.command.burn.ReturnDiscCommand;
import org.dxy.domain.event.burn.BurnBurnedEvent;
import org.dxy.domain.event.burn.BurnMovedEvent;
import org.dxy.domain.event.burn.BurnResourcesAllocatedEvent;
import org.dxy.domain.event.burn.BurnReturnedEvent;
import org.springframework.stereotype.Component;

/**
 * 烧录流程管理器（Process Manager）。
 *
 * <p>流程由应用层 {@code BurnApplicationService.startBurn()} 显式启动，
 * 本管理器监听 Burn 聚合的四步流程事件，路由下一步命令：</p>
 *
 * <pre>
 * 资源已分配 → 移盘 → 刻录 → 还盘 → 流程结束
 * </pre>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BurnManager {

    private final CommandDispatcher dispatcher;

    /**
     * 资源已分配 → 派发移盘
     */
    @Subscribe
    public void on(BurnResourcesAllocatedEvent event) {
        log.info("[BurnManager] 资源已分配 | burnId={}, discId={}, driveId={}",
                event.burnId().value(), event.discId().value(), event.driveId().value());

        dispatcher.dispatch(MoveDiscCommand.builder()
                .burnId(event.burnId())
                .discId(event.discId())
                .driveId(event.driveId())
                .build());
    }

    /**
     * 移盘已成功 → 派发刻录
     */
    @Subscribe
    public void on(BurnMovedEvent event) {
        log.info("[BurnManager] 移盘已成功 | burnId={}", event.burnId().value());

        dispatcher.dispatch(BurnDiscCommand.builder()
                .burnId(event.burnId())
                .discId(event.discId())
                .driveId(event.driveId())
                .build());
    }

    /**
     * 刻录已成功 → 派发还盘
     */
    @Subscribe
    public void on(BurnBurnedEvent event) {
        log.info("[BurnManager] 刻录已成功 | burnId={}", event.burnId().value());

        dispatcher.dispatch(ReturnDiscCommand.builder()
                .burnId(event.burnId())
                .discId(event.discId())
                .driveId(event.driveId())
                .build());
    }

    /**
     * 还盘已完成 → 流程结束
     */
    @Subscribe
    public void on(BurnReturnedEvent event) {
        log.info("[BurnManager] 还盘已完成，流程结束 | burnId={}", event.burnId().value());
    }
}
