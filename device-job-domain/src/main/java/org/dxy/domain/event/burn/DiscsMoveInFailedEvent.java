package org.dxy.domain.event.burn;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

@Builder
public record DiscsMoveInFailedEvent(
        TaskId taskId,
        DiscId discId,
        DriveId driveId,

        String errorCode,   // 设备/系统错误码（可选）
        String reason      // 人可读失败原因
) implements DomainEvent {
}
