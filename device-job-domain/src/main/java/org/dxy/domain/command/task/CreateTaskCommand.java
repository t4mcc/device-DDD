package org.dxy.domain.command.task;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.TaskType;

@Builder
public record CreateTaskCommand(
        TaskId taskId,
        TaskType taskType,
        DiscId sourceDiscId,
        DriveId targetDriveId
) implements Command {
}
