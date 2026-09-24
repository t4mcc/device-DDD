package org.dxy.domain.event.drive;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 领域事件：光驱已正常释放
 */
@Builder
public record DriveReleasedEvent(
        TaskId taskId,
        DriveId driveId
) implements DomainEvent {
}
