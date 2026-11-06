package org.dxy.domain.event.task;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.FileId;
import org.dxy.domain.model.vo.id.TaskId;

import java.util.List;

/**
 * 领域事件：清理任务已创建
 */
@Builder
public record CleanTaskCreatedEvent(
        TaskId taskId,
        List<FileId> fileIds
) implements DomainEvent {
}
