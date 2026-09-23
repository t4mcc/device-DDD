package org.dxy.domain.event.magazine;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.TaskId;

import java.time.LocalDateTime;

@Builder
public record MagazineClosedEvent(
        TaskId taskId,
        MagazineId magazineId,
        LocalDateTime closedTime
) implements DomainEvent {
}
