package org.dxy.domain.event.device;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.TaskId;

import java.time.LocalDateTime;

/**
 * 领域事件：滚筒已旋转对准目标列
 */
@Builder
public record DrumRotatedEvent(
        TaskId taskId,
        DeviceId deviceId,
        Integer column,
        LocalDateTime rotatedTime
) implements DomainEvent {
}
