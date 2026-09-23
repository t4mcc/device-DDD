package org.dxy.domain.event.robot;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.domain.model.vo.id.TaskId;

import java.time.LocalDateTime;

@Builder
public record DiscPickedEvent(
        TaskId taskId,
        RobotId robotId,
        DiscId discId,
        DiscPosition sourceLocation,
        LocalDateTime pickedTime
) implements DomainEvent {
}
