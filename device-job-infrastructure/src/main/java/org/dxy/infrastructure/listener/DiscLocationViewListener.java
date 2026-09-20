package org.dxy.infrastructure.listener;

import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.listener.EventListener;
import org.dxy.domain.event.disc.DiscMovedEvent;
import org.dxy.domain.event.disc.DiscReturnedEvent;
import org.dxy.infrastructure.service.DiscLocationViewService;
import org.dxy.type.po.DiscLocationViewPO;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DiscLocationViewListener implements EventListener<DiscMovedEvent> {

    private final DiscLocationViewService service;

    @Subscribe
    @Override
    public void on(DiscMovedEvent event) {
        DiscLocationViewPO po = DiscLocationViewPO.builder()
                .discId(event.discId().value())
                .deviceId(null)
                .currentDriveId(event.targetDriveId().value())
                .locationType("DRIVE")
                .locationId(event.targetDriveId().value())
                .build();
        service.upsert(po);
        log.info("[DiscLocationView] 光盘移动投影 | discId={}, targetDrive={}", event.discId().value(), event.targetDriveId().value());
    }

    @Subscribe
    public void on(DiscReturnedEvent event) {
        DiscLocationViewPO po = DiscLocationViewPO.builder()
                .discId(event.discId().value())
                .currentDriveId(null)
                .locationType(event.target() != null ? event.target().getType().name() : null)
                .locationId(event.target() != null ? event.target().getResourceId() : null)
                .build();
        service.upsert(po);
        log.info("[DiscLocationView] 光盘归还投影 | discId={}", event.discId().value());
    }
}
