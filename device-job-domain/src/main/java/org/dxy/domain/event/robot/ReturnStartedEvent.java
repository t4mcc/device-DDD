package org.dxy.domain.event.robot;

import org.dxy.domain.model.vo.id.DeviceId;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 领域事件：光盘归还已开始
 */
@Builder
public record ReturnStartedEvent(
        DeviceId deviceId,
        TaskId taskId,
        DiscId discId,
        DriveId sourceDriveId,
        DiscPosition homeLocation
) implements DomainEvent {
}
