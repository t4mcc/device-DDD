package org.dxy.cases.creation;

import org.dxy.domain.command.task.CreateTaskCommand;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.aggregate.TaskFactory;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.TaskType;
import org.springframework.stereotype.Component;

@Component
public class CloseMagazineTaskCreationStrategy implements TaskCreationStrategy {

    @Override
    public boolean supports(TaskType taskType) {
        return taskType == TaskType.CLOSE_MAGAZINE;
    }

    @Override
    public Task create(TaskId taskId, CreateTaskCommand command) {
        return TaskFactory.createCloseMagazine(taskId, command.deviceId(), command.magazineId());
    }
}