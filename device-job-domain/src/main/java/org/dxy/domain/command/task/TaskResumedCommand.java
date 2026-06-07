package org.dxy.domain.command.task;

import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.TaskId;

public record TaskResumedCommand(TaskId taskId) implements Command {
}
