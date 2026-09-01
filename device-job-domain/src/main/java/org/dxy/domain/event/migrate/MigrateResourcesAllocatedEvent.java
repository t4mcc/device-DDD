package org.dxy.domain.event.migrate;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MigrateId;

/**
 * 资源已分配事件（光盘 + 光驱绑定完成）。
 */
@Builder
public record MigrateResourcesAllocatedEvent(
        MigrateId migrateId,
        DiscId discId,
        DriveId driveId
) implements DomainEvent {
}
