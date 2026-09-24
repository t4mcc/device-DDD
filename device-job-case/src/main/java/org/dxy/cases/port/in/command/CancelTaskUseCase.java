package org.dxy.cases.port.in.command;

import org.dxy.domain.command.task.CancelTaskCommand;

/**
 * 用例接口：取消任务
 */
public interface CancelTaskUseCase {
    void execute(CancelTaskCommand command);
}
