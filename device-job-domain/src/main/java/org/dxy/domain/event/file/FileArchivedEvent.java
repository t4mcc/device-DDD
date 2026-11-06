package org.dxy.domain.event.file;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.FileId;
import org.dxy.domain.model.vo.id.LogicalDiscId;

/**
 * 领域事件：文件已归档到光盘。
 */
@Builder
public record FileArchivedEvent(
        FileId fileId,
        LogicalDiscId logicalDiscId
) implements DomainEvent {
}
