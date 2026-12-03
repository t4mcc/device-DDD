package org.dxy.domain.event.robot;

import org.dxy.domain.model.vo.id.DeviceId;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.RobotStatus;

/**
 * 领域事件：机械手状态变更；机械手以 deviceId 标识。
 * <p>机械手不维护搬运目标，目标属于业务调度信息，随命令/流程传递。</p>
 */
@Builder
public record RobotStateChangedEvent(
        DeviceId deviceId,
        RobotStatus oldStatus,
        RobotStatus newStatus
) implements DomainEvent {
}
