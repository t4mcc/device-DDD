package org.dxy.application.listener.device;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.service.BurnProcessService;
import org.dxy.type.event.device.*;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * @ description: 设备事件处理器 - 将设备事件转换为领域操作
 * @ author: dxy
 * @ createTime: 2026/3/17
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DeviceEventListener {

    private final BurnProcessService processService;

    @EventListener
    public void handle(DiscMoveSucceeded event) {

        log.info("DeviceEvent: DiscMoveSucceeded {}", event);

        processService.on(event);
    }

    @EventListener
    public void handle(BurnSucceeded event) {

        log.info("DeviceEvent: BurnSucceeded {}", event);

        processService.on(event);
    }

    @EventListener
    public void handle(DiscReturnSucceeded event) {

        log.info("DeviceEvent: DiscReturnSucceeded {}", event);

        processService.on(event);
    }

    @EventListener
    public void handle(DiscMoveFailed event) {

        log.info("DeviceEvent: DiscMoveFailed {}", event);

        processService.on(event);
    }

    @EventListener
    public void handle(BurnFailed event) {

        log.info("DeviceEvent: BurnFailed {}", event);

        processService.on(event);
    }

    @EventListener
    public void handle(DiscReturnFailed event) {

        log.info("DeviceEvent: DiscReturnFailed {}", event);

        processService.on(event);
    }
}