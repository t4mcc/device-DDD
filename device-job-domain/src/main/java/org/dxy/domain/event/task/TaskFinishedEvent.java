package org.dxy.domain.event.task;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.TaskId;

/**
 * @description 任务完成事件 - 任务成功执行完成，产出结果
 * @date: 2026/1/25 11:27
 * @author dxy
 */
@Builder
public record TaskFinishedEvent(
        TaskId taskId,
        String result
) implements DomainEvent {
}