package org.dxy.domain.event.task;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.TaskType;

@Builder
public record TaskStartedEvent(
        TaskId taskId,
        TaskType taskType
) implements DomainEvent {
}
