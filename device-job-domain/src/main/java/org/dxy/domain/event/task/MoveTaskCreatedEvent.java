package org.dxy.domain.event.task;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 领域事件：装盘任务已创建。
 */
@Builder
public record MoveTaskCreatedEvent(
        TaskId taskId,
        String businessSource,
        DiscId discId,
        DriveId targetDriveId
) implements DomainEvent {
}
