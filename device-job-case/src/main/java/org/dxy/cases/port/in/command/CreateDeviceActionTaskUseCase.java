package org.dxy.cases.port.in.command;

import org.dxy.domain.command.task.CreateDeviceActionTaskCommand;
import org.dxy.type.dto.device.TaskResult;

public interface CreateDeviceActionTaskUseCase {

    TaskResult create(CreateDeviceActionTaskCommand command);
}
