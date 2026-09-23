package org.dxy.domain.command.drive;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;

@Builder
public record LoadDriveCommand(
        TaskId taskId,
        DriveId driveId,
        DiscId discId
) implements Command {
}
