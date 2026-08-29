package org.dxy.domain.event.burn;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.BurnId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

/**
 * 还盘已完成事件。
 */
@Builder
public record BurnReturnedEvent(
        BurnId burnId,
        DiscId discId,
        DriveId driveId
) implements DomainEvent {
}
