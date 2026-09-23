package org.dxy.domain.event.task;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;

@Builder
public record MigrateTaskCreatedEvent(
        TaskId taskId,
        String businessSource,
        DriveId targetDriveId
) implements DomainEvent {
}
