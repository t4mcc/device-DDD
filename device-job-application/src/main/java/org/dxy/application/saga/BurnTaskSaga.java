package org.dxy.application.saga;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.handler.CommandDispatcher;
import org.dxy.domain.command.burn.BurnCommand;
import org.dxy.domain.command.burn.DiscReturnCommand;
import org.dxy.domain.event.burn.*;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * @ description: 刻录任务流程管理器 - Saga模式
 * @ author: dxy
 * @ createTime: 2026/3/17 
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BurnTaskSaga {

    private final CommandDispatcher commandDispatcher;

    // ================= 1️⃣ 移盘完成 → 开始刻录 =================

    @EventListener
    public void on(DiscsMovedInEvent event) {

        log.info("Saga: 移盘完成 -> event={}", event);

        BurnCommand command = BurnCommand.builder()
                .taskId(event.taskId())
                .discId(event.discId())
                .driveId(event.driveId())
                .build();

        commandDispatcher.dispatch(command);
    }

    // ================= 2️⃣ 刻录完成 → 还盘 =================

    @EventListener
    public void on(BurningCompletedEvent event) {

        log.info("Saga: 刻录完成 -> event={}", event);

        DiscReturnCommand command = DiscReturnCommand.builder()
                .taskId(event.taskId())
                .build();

        commandDispatcher.dispatch(command);
    }

    // ================= 4️⃣ 失败 → 统一终止流程 =================

    @EventListener
    public void on(BurnTaskFailedEvent event) {



        // ❗ Saga 只负责“收尾通知”，不做修复
        // 可选：通知监控 / 告警
    }
}