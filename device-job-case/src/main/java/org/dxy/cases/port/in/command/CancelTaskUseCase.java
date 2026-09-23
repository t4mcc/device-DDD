package org.dxy.cases.port.in.command;

import org.dxy.domain.command.task.CancelTaskCommand;

public interface CancelTaskUseCase {
    void execute(CancelTaskCommand command);
}
