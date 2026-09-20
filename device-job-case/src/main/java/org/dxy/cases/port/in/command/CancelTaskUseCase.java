package org.dxy.cases.port.in.command;

import org.dxy.domain.command.task.CancelTaskCommand;
import org.dxy.type.dto.device.TaskResult;

public interface CancelTaskUseCase {
    TaskResult execute(CancelTaskCommand command);
}