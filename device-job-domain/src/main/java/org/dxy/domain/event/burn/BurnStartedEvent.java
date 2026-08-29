package org.dxy.domain.event.burn;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.BurnId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

/**
 * 烧录流程启动事件（资源已分配完成）。
 */
@Builder
public record BurnStartedEvent(
        BurnId burnId,
        DiscId discId,
        DriveId driveId
) implements DomainEvent {
}
