package org.dxy.domain.event.magazine;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 领域事件：盘匣槽位已释放
 */
@Builder
public record SlotReleasedEvent(
        TaskId taskId,
        MagazineId magazineId,
        Integer slotIndex
) implements DomainEvent {
}
