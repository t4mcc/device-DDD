package org.dxy.domain.event.disc;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.DiscStatus;

/**
 * 领域事件：光盘位置/状态已登记
 */
@Builder
public record DiscLocationUpdatedEvent(
        TaskId taskId,
        DiscId discId,
        DiscStatus status,
        DiscPosition location,
        DriveId currentDriveId
) implements DomainEvent {
}
