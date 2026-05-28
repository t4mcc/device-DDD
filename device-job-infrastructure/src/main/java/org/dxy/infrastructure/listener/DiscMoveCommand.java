package org.dxy.infrastructure.listener;

import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

public record DiscMoveCommand(
        TaskId taskId,
        DiscId discId,
        DriveId driveId
) {
}
