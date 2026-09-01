package org.dxy.application.port.in.command;

import org.dxy.type.dto.device.CreateTaskRequest;
import org.dxy.type.dto.device.CreateTaskResult;

public interface CreateTaskUseCase {

    CreateTaskResult execute(CreateTaskRequest request);
}
