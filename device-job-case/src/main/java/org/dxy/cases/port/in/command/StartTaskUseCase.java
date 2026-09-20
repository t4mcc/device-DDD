package org.dxy.cases.port.in.command;

import org.dxy.domain.command.task.CreateTaskCommand;
import org.dxy.type.dto.device.TaskResult;

public interface StartTaskUseCase {
    TaskResult execute(CreateTaskCommand command);
}