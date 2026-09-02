package org.dxy.domain.event.scan;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.ScanId;

/**
 * 还盘完成事件（光盘已归位，光驱已释放）。
 */
@Builder
public record ScanReturnedEvent(
        ScanId scanId,
        DiscId discId,
        DriveId driveId
) implements DomainEvent {
}
