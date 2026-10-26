package org.dxy.domain.event.task;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;

@Builder
public record PickDiscTaskCreatedEvent(
        TaskId taskId,
        DeviceId deviceId,
        DiscId discId
) implements DomainEvent {
}
