package org.dxy.domain.event.alarm;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.TaskId;

@Builder
public record AlarmRaisedEvent(
        String alarmType,
        TaskId taskId,
        Long deviceId,
        String errorMessage
) implements DomainEvent {
}
