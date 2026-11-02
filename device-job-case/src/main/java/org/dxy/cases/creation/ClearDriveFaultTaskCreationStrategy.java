package org.dxy.cases.creation;

import org.dxy.domain.command.task.CreateTaskCommand;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.aggregate.TaskFactory;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.TaskType;
import org.springframework.stereotype.Component;

@Component
public class ClearDriveFaultTaskCreationStrategy implements TaskCreationStrategy {

    @Override
    public boolean supports(TaskType taskType) {
        return taskType == TaskType.CLEAR_DRIVE_FAULT;
    }

    @Override
    public Task create(TaskId taskId, CreateTaskCommand command) {
        return TaskFactory.createClearDriveFault(taskId, command.deviceId(), command.driveId());
    }
}