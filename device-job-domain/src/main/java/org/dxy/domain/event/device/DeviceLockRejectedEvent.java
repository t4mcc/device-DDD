package org.dxy.domain.event.device;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.TaskId;

@Builder
public record DeviceLockRejectedEvent(
        TaskId taskId,
        TaskId currentOwner
) implements DomainEvent {
}
