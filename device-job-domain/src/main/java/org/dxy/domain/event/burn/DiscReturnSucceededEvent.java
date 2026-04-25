package org.dxy.domain.event.burn;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

@Builder
public record DiscReturnSucceededEvent(
        TaskId taskId,
        DiscId discId,
        DriveId driveId
) implements DomainEvent {
}
