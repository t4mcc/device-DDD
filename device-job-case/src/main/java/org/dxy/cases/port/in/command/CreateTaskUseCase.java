package org.dxy.cases.port.in.command;

import org.dxy.domain.command.task.CreateBurnTaskCommand;
import org.dxy.domain.command.task.CreateMigrateTaskCommand;
import org.dxy.domain.command.task.CreateMoveTaskCommand;
import org.dxy.domain.command.task.CreateScanTaskCommand;
import org.dxy.type.dto.device.TaskResult;

public interface CreateTaskUseCase {

    TaskResult createBurn(CreateBurnTaskCommand command);

    TaskResult createScan(CreateScanTaskCommand command);

    TaskResult createMigrate(CreateMigrateTaskCommand command);

    TaskResult createMove(CreateMoveTaskCommand command);
}
