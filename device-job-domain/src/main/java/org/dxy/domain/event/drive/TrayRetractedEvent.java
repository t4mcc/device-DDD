package org.dxy.domain.event.drive;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;

import java.time.LocalDateTime;

/**
 * 领域事件：光驱抽片已收回
 */
@Builder
public record TrayRetractedEvent(
        TaskId taskId,
        DriveId driveId,
        LocalDateTime retractedTime
) implements DomainEvent {
}
