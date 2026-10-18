package org.dxy.domain.event.device;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DeviceId;

import java.time.LocalDateTime;

/**
 * 领域事件：设备已激活（激活是设备聚合自身状态，未激活不能下发任务）
 */
@Builder
public record DeviceActivatedEvent(
        DeviceId deviceId,
        LocalDateTime activatedTime
) implements DomainEvent {
}
