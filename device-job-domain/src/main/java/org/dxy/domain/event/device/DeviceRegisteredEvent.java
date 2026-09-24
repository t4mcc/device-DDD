package org.dxy.domain.event.device;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DeviceId;

/**
 * 领域事件：设备注册成功
 */
@Builder
public record DeviceRegisteredEvent(
        DeviceId deviceId,
        String ip,
        Integer port
) implements DomainEvent {
}
