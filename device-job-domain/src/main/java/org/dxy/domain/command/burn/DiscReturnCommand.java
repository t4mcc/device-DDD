package org.dxy.domain.command.burn;

import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

public record DiscReturnCommand(
        TaskId taskId,      // 任务ID
        DiscId discId,      // 光盘ID
        DriveId driveId     // 驱动器ID
) implements Command {
}

