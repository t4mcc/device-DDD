package org.dxy.domain.event.drive;

import org.dxy.domain.model.vo.id.DeviceId;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;

import java.time.LocalDateTime;

/**
 * 领域事件：光驱已预留
 */
@Builder
public record DriveReservedEvent(
        TaskId taskId,
        DeviceId deviceId,
        DriveId driveId,
        LocalDateTime reservedTime
) implements DomainEvent {
}
