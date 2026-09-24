package org.dxy.cases.port.in.command;

import org.dxy.domain.command.task.CreateBurnTaskCommand;
import org.dxy.domain.command.task.CreateMigrateTaskCommand;
import org.dxy.domain.command.task.CreateMoveTaskCommand;
import org.dxy.domain.command.task.CreateScanTaskCommand;
import org.dxy.type.dto.device.TaskResult;

/**
 * 用例接口：创建任务（刻录/扫描/回迁/移动）
 */
public interface CreateTaskUseCase {

    TaskResult createBurn(CreateBurnTaskCommand command);

    TaskResult createScan(CreateScanTaskCommand command);

    TaskResult createMigrate(CreateMigrateTaskCommand command);

    TaskResult createMove(CreateMoveTaskCommand command);
}
