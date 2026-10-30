package org.dxy.domain.event.robot;

import org.dxy.domain.model.vo.id.DeviceId;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.TaskId;

import java.time.LocalDateTime;

/**
 * 领域事件：机械手已抓盘
 */
@Builder
public record DiscPickedEvent(
        DeviceId deviceId,
        TaskId taskId,
        DiscId discId,
        DiscPosition sourceLocation,
        LocalDateTime pickedTime
) implements DomainEvent {
}
