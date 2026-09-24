package org.dxy.domain.event.magazine;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 领域事件：盘匣槽位已被占用
 */
@Builder
public record SlotOccupiedEvent(
        TaskId taskId,
        MagazineId magazineId,
        Integer slotIndex,
        DiscId discId
) implements DomainEvent {
}
