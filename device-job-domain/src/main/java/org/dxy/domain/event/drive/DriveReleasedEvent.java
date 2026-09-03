package org.dxy.domain.event.drive;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DriveId;

/**
 * 光驱已释放事件（资源释放，空闲光驱数量 +1）。
 */
@Builder
public record DriveReleasedEvent(
        DriveId driveId
) implements DomainEvent {
}
