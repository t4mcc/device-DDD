package org.dxy.domain.event.burn;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

/**
 * @ description: 光盘刻录成功完成
 * @ author: dxy
 * @ createTime: 2026/2/8 11:58
 */

@Builder
public record BurningCompletedEvent(
        TaskId taskId,
        DiscId discId,
        DriveId driveId
) implements DomainEvent {
}

