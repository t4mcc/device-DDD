package org.dxy.domain.event.robot;

import org.dxy.domain.model.vo.id.DeviceId;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.LocationType;

import java.time.LocalDateTime;

/**
 * 领域事件：机械手已放盘
 */
@Builder
public record DiscPlacedEvent(
        DeviceId deviceId,
        TaskId taskId,
        DiscId discId,
        LocationType targetType,
        Long targetRef,
        LocalDateTime placedTime
) implements DomainEvent {
}
