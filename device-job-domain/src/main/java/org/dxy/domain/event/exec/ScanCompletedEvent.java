package org.dxy.domain.event.exec;

import org.dxy.domain.model.vo.id.DeviceId;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.DiscModel;
import org.dxy.domain.model.vo.DiscStatus;

/**
 * 领域事件：扫描完成（外部硬件事实）
 */
@Builder
public record ScanCompletedEvent(
        DeviceId deviceId,
        TaskId taskId,
        DiscId discId,
        DriveId driveId,
        DiscModel model,
        DiscStatus status
) implements DomainEvent {
}
