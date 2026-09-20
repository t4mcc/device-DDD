package org.dxy.cases.listener;

import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.usecase.SyncDeviceResourceUseCaseImpl;
import org.dxy.domain.event.device.DeviceRegisteredEvent;
import org.dxy.type.dto.device.DeviceResourceSyncRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class DeviceRegisteredEventListener implements EventListener<DeviceRegisteredEvent> {

    private final SyncDeviceResourceUseCaseImpl syncDeviceResourceUseCase;

    @Override
    @Subscribe
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void on(DeviceRegisteredEvent event) {
        log.info("device registered: {}, start syncing resources", event.deviceName());

        syncDeviceResourceUseCase.syncAndCollect(
                DeviceResourceSyncRequest.builder()
                        .deviceName(event.deviceName())
                        .host(event.host())
                        .port(event.port())
                        .build());
    }
}
