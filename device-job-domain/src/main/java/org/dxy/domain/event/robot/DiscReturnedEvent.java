package org.dxy.domain.event.robot;

import org.dxy.domain.model.vo.id.DeviceId;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 领域事件：光盘已归还到原位
 */
@Builder
public record DiscReturnedEvent(
        DeviceId deviceId,
        TaskId taskId,
        DiscId discId,
        DriveId sourceDriveId,
        DiscPosition homeLocation
) implements DomainEvent {
}
