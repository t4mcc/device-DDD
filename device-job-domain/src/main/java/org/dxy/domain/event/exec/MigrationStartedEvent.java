package org.dxy.domain.event.exec;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;

@Builder
public record MigrationStartedEvent(
        Long deviceId,
        TaskId taskId,
        DiscId discId,
        DriveId driveId
) implements DomainEvent {
}
