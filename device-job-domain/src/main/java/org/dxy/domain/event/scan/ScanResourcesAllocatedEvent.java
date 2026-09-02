package org.dxy.domain.event.scan;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.ScanId;

/**
 * 资源已分配事件（光盘 + 光驱绑定完成）。
 */
@Builder
public record ScanResourcesAllocatedEvent(
        ScanId scanId,
        DiscId discId,
        DriveId driveId
) implements DomainEvent {
}
