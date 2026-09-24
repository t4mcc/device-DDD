package org.dxy.domain.event.device;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.TaskId;

import java.time.LocalDateTime;

/**
 * 领域事件：设备执行权已授予
 */
@Builder
public record DeviceLockAcquiredEvent(
        TaskId taskId,
        DeviceId deviceId,
        LocalDateTime acquiredTime
) implements DomainEvent {
}
