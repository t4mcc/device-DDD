package org.dxy.domain.event.migrate;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MigrateId;

/**
 * 回迁完成事件（数据已从光盘读取）。
 */
@Builder
public record MigrateFetchedEvent(
        MigrateId migrateId,
        DiscId discId,
        DriveId driveId
) implements DomainEvent {
}
