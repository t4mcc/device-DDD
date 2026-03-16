package org.dxy.domain.event.task;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.constant.BurnStep;
import org.dxy.type.constant.TaskStatus;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/3/16 22:47
 */
@Builder
public record BurnTaskCreatedEvent (
        TaskId taskId,
        BurnStep step,
        TaskStatus taskStatus,
        DiscId discId,
        DriveId driveId
) implements DomainEvent {
}

