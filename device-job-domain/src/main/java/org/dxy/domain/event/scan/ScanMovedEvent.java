package org.dxy.domain.event.scan;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.ScanId;

/**
 * 移盘完成事件（光盘已移入光驱）。
 */
@Builder
public record ScanMovedEvent(
        ScanId scanId,
        DiscId discId,
        DriveId driveId
) implements DomainEvent {
}
