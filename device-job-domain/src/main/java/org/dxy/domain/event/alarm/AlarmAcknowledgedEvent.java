package org.dxy.domain.event.alarm;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;

/** 告警确认事件。 */
@Builder
public record AlarmAcknowledgedEvent(
        Long alarmId,
        Long operatorId
) implements DomainEvent {
}
