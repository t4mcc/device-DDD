package org.dxy.domain.event.task;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.ResourceId;
import org.dxy.domain.model.vo.TaskId;

/**
 * @description 任务分配事件 - 任务已成功分配执行资源（如光驱/工位/设备）
 * @date: 2026/1/25 11:27
 * @author dxy
 */
@Builder
public record TaskAssignedEvent(
        TaskId taskId,
        ResourceId resourceId
) implements DomainEvent {
}