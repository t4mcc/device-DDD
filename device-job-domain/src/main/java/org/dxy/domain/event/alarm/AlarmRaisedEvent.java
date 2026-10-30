package org.dxy.domain.event.alarm;

import org.dxy.domain.model.vo.id.DeviceId;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 领域事件：告警已触发
 */
@Builder
public record AlarmRaisedEvent(
        String alarmType,
        TaskId taskId,
        DeviceId deviceId,
        String errorMessage
) implements DomainEvent {
}
