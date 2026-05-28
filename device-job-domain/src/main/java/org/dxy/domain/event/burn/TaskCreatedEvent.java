package org.dxy.domain.event.burn;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.TaskType;

@Builder
public record TaskCreatedEvent(
        TaskId taskId,
        TaskType taskType
) implements DomainEvent {
}
