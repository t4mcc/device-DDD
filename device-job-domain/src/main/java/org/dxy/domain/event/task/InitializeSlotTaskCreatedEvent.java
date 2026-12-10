package org.dxy.domain.event.task;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 领域事件：初始化盘匣槽位任务已创建。
 */
@Builder
public record InitializeSlotTaskCreatedEvent(
        TaskId taskId,
        DeviceId deviceId,
        MagazineId magazineId,
        int slotIndex
) implements DomainEvent {
}
