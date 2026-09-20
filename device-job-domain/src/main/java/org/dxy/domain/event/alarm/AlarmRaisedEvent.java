package org.dxy.domain.event.alarm;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.TaskId;

@Builder
public record AlarmRaisedEvent(
        String alarmType,
        TaskId taskId,
        DeviceId deviceId,
        String errorMessage
) implements DomainEvent {
}
