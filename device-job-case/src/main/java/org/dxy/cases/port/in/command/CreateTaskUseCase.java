package org.dxy.cases.port.in.command;

import org.dxy.domain.command.task.CreateTaskCommand;
import org.dxy.type.dto.device.TaskResult;

/**
 * 用例接口：创建任务。
 */
public interface CreateTaskUseCase {

    TaskResult create(CreateTaskCommand command);
}
