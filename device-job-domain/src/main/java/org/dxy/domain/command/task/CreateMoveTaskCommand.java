package org.dxy.domain.command.task;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.TaskId;

@Builder
public record CreateMoveTaskCommand(
        TaskId taskId,
        String businessSource,
        DiscPosition sourceLocation,
        DiscPosition targetLocation
) implements Command {
}
