package org.dxy.domain.event.alarm;

import org.dxy.domain.model.vo.id.DeviceId;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.TaskId;

import java.time.LocalDateTime;

/**
 * 领域事件：告警已触发
 */
@Builder
public record AlarmRaisedEvent(
        Long alarmId,
        String alarmType,
        TaskId taskId,
        DeviceId deviceId,
        String errorCode,
        String errorMessage,
        LocalDateTime raisedTime
) implements DomainEvent {
}
