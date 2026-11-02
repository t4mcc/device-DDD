package org.dxy.domain.event.device;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.DeviceStatus;

/**
 * 领域事件：设备状态变更
 */
@Builder
public record DeviceStatusChangedEvent(
        DeviceId deviceId,
        DeviceStatus oldStatus,
        DeviceStatus newStatus
) implements DomainEvent {
}
