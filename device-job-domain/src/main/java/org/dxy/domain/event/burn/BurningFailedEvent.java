package org.dxy.domain.event.burn;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

@Builder
public record BurningFailedEvent(
        TaskId taskId,      // 任务ID
        DiscId discId,      // 光盘ID
        DriveId driveId,    // 驱动器ID
        String errorCode,   // 设备/系统错误码（可选）
        String reason       // 失败原因描述
) implements DomainEvent {
}
