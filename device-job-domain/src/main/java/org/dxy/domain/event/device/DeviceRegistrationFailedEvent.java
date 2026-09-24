package org.dxy.domain.event.device;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DeviceId;

/**
 * 领域事件：设备注册失败
 */
@Builder
public record DeviceRegistrationFailedEvent(
        DeviceId deviceId,
        String errorCode,
        String errorMessage
) implements DomainEvent {
}
