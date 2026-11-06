package org.dxy.domain.event.file;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.FileId;
import org.dxy.domain.model.vo.id.LogicalDiscId;

/**
 * 领域事件：对象存储在线副本已恢复。
 */
@Builder
public record FileOnlineRestoredEvent(
        FileId fileId,
        LogicalDiscId logicalDiscId
) implements DomainEvent {
}
