package org.dxy.domain.event.task;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 领域事件：扫描任务已创建
 */
@Builder
public record ScanTaskCreatedEvent(
        TaskId taskId,
        String businessSource,
        DriveId targetDriveId
) implements DomainEvent {
}
