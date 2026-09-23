package org.dxy.domain.event.magazine;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.TaskId;

@Builder
public record SlotOccupiedEvent(
        TaskId taskId,
        MagazineId magazineId,
        Integer slotIndex,
        DiscId discId
) implements DomainEvent {
}
