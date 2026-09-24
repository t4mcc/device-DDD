package org.dxy.domain.event.robot;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 领域事件：掉盘/卡盘异常暂态
 */
@Builder
public record DiscDropAbnormalEvent(
        TaskId taskId,
        RobotId robotId,
        DiscId discId,
        String abnormalPosition,
        String errorCode
) implements DomainEvent {
}
