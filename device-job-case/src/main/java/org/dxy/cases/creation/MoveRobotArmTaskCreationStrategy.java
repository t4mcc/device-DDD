package org.dxy.cases.creation;

import org.dxy.domain.command.task.CreateTaskCommand;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.aggregate.TaskFactory;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.TaskType;
import org.springframework.stereotype.Component;

@Component
public class MoveRobotArmTaskCreationStrategy implements TaskCreationStrategy {

    @Override
    public boolean supports(TaskType taskType) {
        return taskType == TaskType.MOVE_ROBOT_ARM;
    }

    @Override
    public Task create(TaskId taskId, CreateTaskCommand command) {
        return TaskFactory.createMoveRobotArm(taskId, command.deviceId(),
                command.targetLayer(), command.targetSlot());
    }
}
