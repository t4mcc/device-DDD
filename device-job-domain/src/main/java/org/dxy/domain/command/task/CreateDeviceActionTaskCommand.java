package org.dxy.domain.command.task;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.TaskType;

@Builder
public record CreateDeviceActionTaskCommand(
        TaskId taskId,
        String businessSource,
        TaskType taskType,
        DeviceId deviceId,
        MagazineId magazineId,
        DiscId discId,
        DriveId driveId,
        DiscPosition targetLocation
) implements Command {
}
