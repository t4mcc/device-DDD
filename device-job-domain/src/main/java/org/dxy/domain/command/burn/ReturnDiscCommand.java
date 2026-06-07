package org.dxy.domain.command.burn;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.TaskType;

@Builder
public record ReturnDiscCommand(
        TaskId taskId,
        TaskType taskType,
        DiscId discId,
        DriveId driveId
) implements Command {
}
