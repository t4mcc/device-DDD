package org.dxy.domain.event.task;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.TaskType;

@Builder
public record TaskFailedEvent(
        TaskId taskId,
        TaskType taskType,
        String errorCode,
        String errorReason
) implements DomainEvent {
}
