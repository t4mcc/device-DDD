package org.dxy.domain.event.task;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.TaskType;

@Builder
public record DeviceActionTaskCreatedEvent(
        TaskId taskId,
        String businessSource,
        TaskType taskType,
        DeviceId deviceId,
        MagazineId magazineId,
        DiscId discId,
        DriveId driveId,
        DiscPosition targetLocation
) implements DomainEvent {
}
