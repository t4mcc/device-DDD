package org.dxy.application.process;

import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.handler.CommandDispatcher;
import org.dxy.domain.command.scan.MoveDiscCommand;
import org.dxy.domain.command.scan.ReturnDiscCommand;
import org.dxy.domain.command.scan.ScanDiscCommand;
import org.dxy.domain.event.scan.ScanMovedEvent;
import org.dxy.domain.event.scan.ScanResourcesAllocatedEvent;
import org.dxy.domain.event.scan.ScanReturnedEvent;
import org.dxy.domain.event.scan.ScanScannedEvent;
import org.springframework.stereotype.Component;

/**
 * 扫描流程管理器（Process Manager）。
 *
 * <p>流程由应用层启动，本管理器监听 Scan 聚合的四步流程事件，路由下一步命令：</p>
 *
 * <pre>
 * 资源已分配 → 移盘 → 扫描 → 还盘 → 流程结束
 * </pre>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ScanManager {

    private final CommandDispatcher dispatcher;

    /**
     * 资源已分配 → 派发移盘
     */
    @Subscribe
    public void on(ScanResourcesAllocatedEvent event) {
        log.info("[ScanManager] 资源已分配 | scanId={}, discId={}, driveId={}",
                event.scanId().value(), event.discId().value(), event.driveId().value());

        dispatcher.dispatch(MoveDiscCommand.builder()
                .scanId(event.scanId())
                .discId(event.discId())
                .driveId(event.driveId())
                .build());
    }

    /**
     * 移盘已成功 → 派发扫描
     */
    @Subscribe
    public void on(ScanMovedEvent event) {
        log.info("[ScanManager] 移盘已成功 | scanId={}", event.scanId().value());

        dispatcher.dispatch(ScanDiscCommand.builder()
                .scanId(event.scanId())
                .discId(event.discId())
                .driveId(event.driveId())
                .build());
    }

    /**
     * 扫描已成功 → 派发还盘
     */
    @Subscribe
    public void on(ScanScannedEvent event) {
        log.info("[ScanManager] 扫描已成功 | scanId={}", event.scanId().value());

        dispatcher.dispatch(ReturnDiscCommand.builder()
                .scanId(event.scanId())
                .discId(event.discId())
                .driveId(event.driveId())
                .build());
    }

    /**
     * 还盘已完成 → 流程结束
     */
    @Subscribe
    public void on(ScanReturnedEvent event) {
        log.info("[ScanManager] 还盘已完成，流程结束 | scanId={}", event.scanId().value());
    }
}
