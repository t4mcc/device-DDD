package org.dxy.domain.event.device;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.TaskId;

@Builder
public record DeviceRegisteredEvent(
        DeviceId deviceId,
        TaskId taskId,
        String deviceName,
        String host,
        Integer port
) implements DomainEvent {
}
