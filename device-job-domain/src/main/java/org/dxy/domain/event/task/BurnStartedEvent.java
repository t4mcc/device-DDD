package org.dxy.domain.event.task;

import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.constant.BurnStep;

/**
 * @ description: 刻录开始事件
 * @ author: dxy
 * @ createTime: 2026/3/16 22:52
 */
public record BurnStartedEvent(
        TaskId taskId,
        BurnStep step,
        DiscId discId,
        DriveId driveId
) implements DomainEvent {
}