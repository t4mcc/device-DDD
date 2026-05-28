package org.dxy.domain.event.burn;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.constant.TaskType;

@Builder
public record DiscReturnFailedEvent(
        TaskId taskId,
        DiscId discId,
        DriveId driveId,
        TaskType taskType,
        String errorCode,
        String errorReason
) implements DomainEvent {
}
