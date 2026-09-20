package org.dxy.domain.event.device;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DeviceId;

@Builder
public record DeviceRegisteredEvent(
        DeviceId deviceId,
        String deviceName,
        String host,
        Integer port
) implements DomainEvent {
}
