package org.dxy.domain.event.task;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

/**
 * 业务层光盘就绪
 */
@Builder
public record DiscPlacedIntoDriveEvent(
        TaskId taskId,       // 任务 ID
        DiscId discId,       // 光盘 ID
        DriveId driveId      // 驱动器 ID
) implements DomainEvent {
}

