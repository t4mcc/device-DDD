package org.dxy.domain.event.disc;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 领域事件：光盘位置已登记
 */
@Builder
public record DiscLocationUpdatedEvent(
        TaskId taskId,
        DiscId discId,
        DiscLocation location
) implements DomainEvent {
}
