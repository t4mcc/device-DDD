package org.dxy.domain.event.device;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DeviceId;

import java.time.LocalDateTime;

/**
 * 领域事件：设备已停用（激活的反向状态）
 */
@Builder
public record DeviceDeactivatedEvent(
        DeviceId deviceId,
        LocalDateTime deactivatedTime
) implements DomainEvent {
}
