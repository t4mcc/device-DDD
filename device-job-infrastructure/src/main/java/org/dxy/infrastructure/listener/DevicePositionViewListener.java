package org.dxy.infrastructure.listener;

import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.listener.EventListener;
import org.dxy.domain.event.drive.DriveStatusChangedEvent;
import org.dxy.infrastructure.service.DevicePositionViewService;
import org.dxy.type.po.DevicePositionViewPO;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DevicePositionViewListener implements EventListener<DriveStatusChangedEvent> {

    private final DevicePositionViewService service;

    @Subscribe
    @Override
    public void on(DriveStatusChangedEvent event) {
        DevicePositionViewPO po = DevicePositionViewPO.builder()
                .driveId(event.driveId().value())
                .oldStatus(event.oldStatus() != null ? event.oldStatus().name() : null)
                .newStatus(event.newStatus() != null ? event.newStatus().name() : null)
                .build();
        service.insert(po);
        log.info("[DevicePositionView] 光驱状态变更投影 | driveId={}, {} -> {}", event.driveId().value(), event.oldStatus(), event.newStatus());
    }
}
