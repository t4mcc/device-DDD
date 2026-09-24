package org.dxy.domain.event.magazine;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.TaskId;

import java.time.LocalDateTime;

/**
 * 领域事件：盘匣已关闭
 */
@Builder
public record MagazineClosedEvent(
        TaskId taskId,
        MagazineId magazineId,
        LocalDateTime closedTime
) implements DomainEvent {
}
