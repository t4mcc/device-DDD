package org.dxy.domain.event.robot;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.type.constant.RobotStatus;

/**
 * 领域事件：机械手状态变更（可携带 zPosition）
 */
@Builder
public record RobotStateChangedEvent(
        RobotId robotId,
        RobotStatus oldStatus,
        RobotStatus newStatus,
        Integer zPosition
) implements DomainEvent {
}
