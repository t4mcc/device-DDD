package org.dxy.domain.event.robot;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.type.constant.RobotStatus;

@Builder
public record RobotStateChangedEvent(
        RobotId robotId,
        RobotStatus oldStatus,
        RobotStatus newStatus
) implements DomainEvent {
}
