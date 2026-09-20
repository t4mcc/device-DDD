package org.dxy.domain.command.task;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.Location;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;

@Builder
public record ReturnDiscCommand(
        TaskId taskId,
        DiscId discId,
        DriveId sourceDriveId,
        Location target
) implements Command {
}
