package org.dxy.domain.event.disc;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;

@Builder
public record DiscMoveStartedEvent(
        TaskId taskId,
        DiscId discId,
        DiscPosition source,
        DriveId targetDriveId
) implements DomainEvent {
}
