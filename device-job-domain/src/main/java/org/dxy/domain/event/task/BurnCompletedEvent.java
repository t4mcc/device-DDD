package org.dxy.domain.event.task;

import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.constant.BurnStep;

/**
 * @ description: 刻录完成事件
 * @ author: dxy
 * @ createTime: 2026/3/16 22:53
 */
public record BurnCompletedEvent(
        TaskId taskId,
        BurnStep step,
        DiscId discId,
        DriveId driveId
) implements DomainEvent {
}