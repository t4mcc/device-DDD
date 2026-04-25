package org.dxy.domain.command.burn;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.TaskId;

@Builder
public record BurnTaskCreatedCommand(TaskId taskId) implements Command {
}
