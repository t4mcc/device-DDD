package org.dxy.domain.event.device;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.TaskId;

import java.time.LocalDateTime;

@Builder
public record DeviceLockAcquiredEvent(
        TaskId taskId,
        LocalDateTime acquiredTime
) implements DomainEvent {
}
