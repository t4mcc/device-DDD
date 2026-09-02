package org.dxy.domain.event.scan;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.ScanId;

/**
 * 扫描完成事件（数据已从光盘读取）。
 */
@Builder
public record ScanScannedEvent(
        ScanId scanId,
        DiscId discId,
        DriveId driveId
) implements DomainEvent {
}
