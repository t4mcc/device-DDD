package org.dxy.domain.event.task;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.TaskType;

@Builder
public record TaskCreatedEvent(
        TaskId taskId,
        TaskType taskType,
        DiscId sourceDiscId,
        DriveId targetDriveId
) implements DomainEvent {
}
