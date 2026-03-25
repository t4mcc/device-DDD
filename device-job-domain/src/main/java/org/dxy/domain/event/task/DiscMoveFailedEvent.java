package org.dxy.domain.event.task;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

@Builder
public record DiscMoveFailedEvent(
        TaskId taskId,
        DiscId discId,
        DriveId driveId,

        String reason,      // 人可读失败原因
        String errorCode   // 设备/系统错误码（可选）
) implements DomainEvent {
}
