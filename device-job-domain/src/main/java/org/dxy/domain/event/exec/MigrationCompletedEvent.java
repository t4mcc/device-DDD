package org.dxy.domain.event.exec;

import org.dxy.domain.model.vo.id.DeviceId;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 领域事件：回迁完成（外部硬件事实）
 */
@Builder
public record MigrationCompletedEvent(
        DeviceId deviceId,
        TaskId taskId,
        DiscId discId,
        DriveId driveId,
        String result
) implements DomainEvent {
}
