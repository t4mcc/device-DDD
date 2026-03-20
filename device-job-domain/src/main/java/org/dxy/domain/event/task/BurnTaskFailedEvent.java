package org.dxy.domain.event.task;

import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.constant.BurnStep;
import org.dxy.type.constant.TaskStatus;

/**
 * @ description: 刻录任务失败事件
 * @ author: dxy
 * @ createTime: 2026/3/16 22:55
 */
public record BurnTaskFailedEvent(
        TaskId taskId,
        BurnStep step,
        TaskStatus taskStatus,
        DiscId discId,
        DriveId driveId,
        String errorCode,
        String reason
) implements DomainEvent {
}