package org.dxy.domain.event.robot;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 领域事件：光盘归还失败
 */
@Builder
public record ReturnFailedEvent(
        Long deviceId,
        TaskId taskId,
        DiscId discId,
        String errorCode,
        String reason
) implements DomainEvent {
}
