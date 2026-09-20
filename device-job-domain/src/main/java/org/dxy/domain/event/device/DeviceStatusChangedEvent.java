package org.dxy.domain.event.device;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.type.constant.DeviceStatus;

@Builder
public record DeviceStatusChangedEvent(
        DeviceId deviceId,
        DeviceStatus oldStatus,
        DeviceStatus newStatus
) implements DomainEvent {
}
