package org.dxy.domain.event.disc;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.TaskType;

@Builder
public record DiscLoadedToDriveEvent(
        DiscId discId,
        DriveId driveId,
        TaskId taskId,
        TaskType taskType,
        RobotId robotId
) implements DomainEvent {
}
