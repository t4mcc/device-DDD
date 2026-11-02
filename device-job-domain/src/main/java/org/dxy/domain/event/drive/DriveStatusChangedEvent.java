package org.dxy.domain.event.drive;

import org.dxy.domain.model.vo.id.DeviceId;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.DriveStatus;

/**
 * 领域事件：光驱状态变更
 */
@Builder
public record DriveStatusChangedEvent(
        DeviceId deviceId,
        DriveId driveId,
        DriveStatus oldStatus,
        DriveStatus newStatus
) implements DomainEvent {
}
