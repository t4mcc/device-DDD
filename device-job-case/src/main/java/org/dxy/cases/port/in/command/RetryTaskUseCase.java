package org.dxy.cases.port.in.command;

import org.dxy.domain.command.task.RetryTaskCommand;
import org.dxy.type.dto.device.TaskResult;

public interface RetryTaskUseCase {
    TaskResult execute(RetryTaskCommand command);
}