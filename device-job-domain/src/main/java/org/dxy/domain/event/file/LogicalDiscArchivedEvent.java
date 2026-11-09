package org.dxy.domain.event.file;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.LogicalDiscId;

/**
 * 逻辑盘文件已完成归档状态收敛。
 */
@Builder
public record LogicalDiscArchivedEvent(
        LogicalDiscId logicalDiscId
) implements DomainEvent {
}
