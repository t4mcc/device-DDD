package org.dxy.trigger.http;

import org.dxy.cases.port.in.command.CreateTaskUseCase;
import org.dxy.domain.command.task.CreateBurnTaskCommand;
import org.dxy.domain.command.task.CreateMigrateTaskCommand;
import org.dxy.domain.command.task.CreateMoveTaskCommand;
import org.dxy.domain.command.task.CreateScanTaskCommand;
import org.dxy.type.dto.device.TaskResult;
import org.dxy.type.dto.task.MoveTaskRequest;
import org.dxy.type.vo.R;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 装盘请求映射：只接收光盘 ID 与目标光驱 ID，任务 ID 由后端生成。
 */
class TaskControllerTest {

    @Test
    void createMovePassesDiscAndDrive() {
        CapturingCreateTaskUseCase useCase = new CapturingCreateTaskUseCase();
        TaskController controller = new TaskController(useCase, null, null, null);

        R<TaskResult> response = controller.createMove(new MoveTaskRequest(10L, 20L));

        assertEquals(0, response.getCode());
        assertTrue(response.isOk());
        assertNotNull(useCase.moveCommand);
        assertEquals(10L, useCase.moveCommand.discId().value());
        assertEquals(20L, useCase.moveCommand.targetDriveId().value());
    }

    @Test
    void createMoveRejectsMissingDisc() {
        CapturingCreateTaskUseCase useCase = new CapturingCreateTaskUseCase();
        TaskController controller = new TaskController(useCase, null, null, null);

        R<TaskResult> response = controller.createMove(new MoveTaskRequest(null, 20L));

        assertNotEquals(0, response.getCode());
        assertNull(useCase.moveCommand, "缺少光盘 ID 不应下发命令");
    }

    @Test
    void createMoveRejectsMissingDrive() {
        CapturingCreateTaskUseCase useCase = new CapturingCreateTaskUseCase();
        TaskController controller = new TaskController(useCase, null, null, null);

        R<TaskResult> response = controller.createMove(new MoveTaskRequest(10L, null));

        assertNotEquals(0, response.getCode());
        assertNull(useCase.moveCommand, "缺少光驱 ID 不应下发命令");
    }

    private static class CapturingCreateTaskUseCase implements CreateTaskUseCase {

        private CreateMoveTaskCommand moveCommand;

        @Override
        public TaskResult createBurn(CreateBurnTaskCommand command) {
            return null;
        }

        @Override
        public TaskResult createScan(CreateScanTaskCommand command) {
            return null;
        }

        @Override
        public TaskResult createMigrate(CreateMigrateTaskCommand command) {
            return null;
        }

        @Override
        public TaskResult createMove(CreateMoveTaskCommand command) {
            this.moveCommand = command;
            return TaskResult.builder().taskId(999L).taskType("MOVE").status("RUNNING").build();
        }
    }
}
