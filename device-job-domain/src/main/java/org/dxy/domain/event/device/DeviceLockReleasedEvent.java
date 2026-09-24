package org.dxy.domain.event.device;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.TaskId;

import java.time.LocalDateTime;

@Builder
public record DeviceLockReleasedEvent(
        TaskId taskId,
        DeviceId deviceId,
        LocalDateTime releasedTime
) implements DomainEvent {
}
