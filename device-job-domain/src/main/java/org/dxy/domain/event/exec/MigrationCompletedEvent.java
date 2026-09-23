package org.dxy.domain.event.exec;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.TaskId;

@Builder
public record MigrationCompletedEvent(
        Long deviceId,
        TaskId taskId,
        DiscId discId,
        String result
) implements DomainEvent {
}
