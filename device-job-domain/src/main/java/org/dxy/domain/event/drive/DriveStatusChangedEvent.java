package org.dxy.domain.event.drive;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.constant.DriveStatus;

/**
 * 领域事件：光驱状态变更
 */
@Builder
public record DriveStatusChangedEvent(
        Long deviceId,
        DriveId driveId,
        DriveStatus oldStatus,
        DriveStatus newStatus
) implements DomainEvent {
}
