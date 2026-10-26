package org.dxy.domain.event.task;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.id.DeviceId;

@Builder
public record ClearRobotFaultTaskCreatedEvent(
        TaskId taskId,
        DeviceId deviceId
) implements DomainEvent {
}
