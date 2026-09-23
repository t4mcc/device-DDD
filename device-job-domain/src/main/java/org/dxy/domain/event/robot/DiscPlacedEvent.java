package org.dxy.domain.event.robot;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.LocationType;

import java.time.LocalDateTime;

@Builder
public record DiscPlacedEvent(
        TaskId taskId,
        RobotId robotId,
        DiscId discId,
        LocationType targetType,
        Long targetRef,
        LocalDateTime placedTime
) implements DomainEvent {
}
