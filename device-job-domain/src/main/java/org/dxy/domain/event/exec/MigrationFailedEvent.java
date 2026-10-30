package org.dxy.domain.event.exec;

import org.dxy.domain.model.vo.id.DeviceId;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 领域事件：回迁失败（外部硬件事实）
 */
@Builder
public record MigrationFailedEvent(
        DeviceId deviceId,
        TaskId taskId,
        DiscId discId,
        DriveId driveId,
        String errorCode,
        String reason
) implements DomainEvent {
}
