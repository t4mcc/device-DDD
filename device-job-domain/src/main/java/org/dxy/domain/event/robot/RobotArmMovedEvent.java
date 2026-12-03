package org.dxy.domain.event.robot;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.CarryTarget;
import org.dxy.domain.model.vo.id.DeviceId;

/**
 * 领域事件：机械手已移动到业务目标位置。
 * <p>目标属于业务调度信息，只随事件表达“已发生的事实”，不作为机械手状态持久化。</p>
 */
@Builder
public record RobotArmMovedEvent(
        DeviceId deviceId,
        CarryTarget target
) implements DomainEvent {
}
