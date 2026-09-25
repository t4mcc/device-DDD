package org.dxy.domain.event.device;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.TaskId;

import java.time.LocalDateTime;

/** 领域事件：转筒已旋转，目标列对准机械手 */
@Builder
public record DrumRotatedEvent(
        DeviceId deviceId,
        TaskId taskId,
        Integer fromColumn,
        Integer toColumn,
        LocalDateTime rotatedTime
) implements DomainEvent {
}
