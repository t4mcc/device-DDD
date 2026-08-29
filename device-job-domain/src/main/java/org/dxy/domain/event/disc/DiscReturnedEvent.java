package org.dxy.domain.event.disc;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.BurnId;
import org.dxy.domain.model.vo.id.DiscId;

/**
 * 光盘已归还事件（资源释放，可用光盘数量 +1）。
 */
@Builder
public record DiscReturnedEvent(
        BurnId burnId,
        DiscId discId
) implements DomainEvent {
}
