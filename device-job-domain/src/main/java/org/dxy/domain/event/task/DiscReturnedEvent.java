package org.dxy.domain.event.task;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.constant.BurnStep;
import org.dxy.type.constant.TaskStatus;

@Builder
public record DiscReturnedEvent(
        TaskId taskId,
        BurnStep step,
        TaskStatus taskStatus,
        DiscId discId,
        DriveId driveId
) implements DomainEvent {
}
