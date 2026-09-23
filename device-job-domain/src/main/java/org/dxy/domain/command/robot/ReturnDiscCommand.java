package org.dxy.domain.command.robot;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.TaskId;

@Builder
public record ReturnDiscCommand(
        TaskId taskId,
        DiscId discId
) implements Command {
}
