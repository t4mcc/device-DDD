package org.dxy.domain.event.drive;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 领域事件：光驱已强制释放（失败兜底）
 */
@Builder
public record DriveForceReleasedEvent(
        TaskId taskId,
        DriveId driveId,
        String reason
) implements DomainEvent {
}
