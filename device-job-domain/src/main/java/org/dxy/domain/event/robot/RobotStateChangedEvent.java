package org.dxy.domain.event.robot;

import org.dxy.domain.model.vo.id.DeviceId;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.CarryTarget;
import org.dxy.domain.model.vo.RobotStatus;

/**
 * 领域事件：机械手状态变更（可携带目标位置）；机械手由 deviceId 标识
 */
@Builder
public record RobotStateChangedEvent(
        DeviceId deviceId,
        RobotStatus oldStatus,
        RobotStatus newStatus,
        CarryTarget target
) implements DomainEvent {
}
