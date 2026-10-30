package org.dxy.domain.event.robot;

import org.dxy.domain.model.vo.id.DeviceId;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.CarryTarget;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 领域事件：机械手携带移动完成
 */
@Builder
public record DiscMovedEvent(
        DeviceId deviceId,
        TaskId taskId,
        DiscId discId,
        CarryTarget target
) implements DomainEvent {
}
