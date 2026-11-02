package org.dxy.domain.event.task;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.TaskType;

/**
 * 领域事件：自动发现的可用光盘与光驱
 */
@Builder
public record DiscAndDriveFoundEvent(
        TaskId taskId,
        TaskType taskType,
        DiscId discId,
        DriveId driveId
) implements DomainEvent {
}
