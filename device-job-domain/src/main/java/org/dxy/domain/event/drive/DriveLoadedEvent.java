package org.dxy.domain.event.drive;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 领域事件：光驱已装载光盘
 */
@Builder
public record DriveLoadedEvent(
        TaskId taskId,
        DriveId driveId,
        DiscId discId
) implements DomainEvent {
}
