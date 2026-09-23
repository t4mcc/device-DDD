package org.dxy.domain.event.drive;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;

import java.time.LocalDateTime;

@Builder
public record TrayEjectedEvent(
        TaskId taskId,
        DriveId driveId,
        LocalDateTime ejectedTime
) implements DomainEvent {
}
