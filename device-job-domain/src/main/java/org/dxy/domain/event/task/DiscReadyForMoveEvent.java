package org.dxy.domain.event.task;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

/**
 * 光盘可以移动了
 * @param taskId
 * @param discId
 * @param driveId
 */
@Builder
public record DiscReadyForMoveEvent(
        TaskId taskId,
        DiscId discId,
        DriveId driveId
) implements DomainEvent {
}
