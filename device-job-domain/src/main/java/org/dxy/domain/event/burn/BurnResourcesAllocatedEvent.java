package org.dxy.domain.event.burn;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.BurnId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

/**
 * 资源已分配事件（光盘 + 光驱绑定完成）。
 */
@Builder
public record BurnResourcesAllocatedEvent(
        BurnId burnId,
        DiscId discId,
        DriveId driveId
) implements DomainEvent {
}
