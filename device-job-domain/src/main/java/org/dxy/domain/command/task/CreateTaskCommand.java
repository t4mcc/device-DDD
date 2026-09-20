package org.dxy.domain.command.task;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.Location;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.TaskType;

@Builder
public record CreateTaskCommand(
        TaskId taskId,
        TaskType taskType,
        Location source,
        Location target
) implements Command {
}
