package org.dxy.domain.event.device;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 领域事件：设备执行权被拒（已被其他任务持有）
 */
@Builder
public record DeviceLockRejectedEvent(
        TaskId taskId,
        DeviceId deviceId,
        TaskId currentOwner
) implements DomainEvent {
}
