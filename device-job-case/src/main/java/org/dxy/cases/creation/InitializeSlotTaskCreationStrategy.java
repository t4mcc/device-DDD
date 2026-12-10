package org.dxy.cases.creation;

import org.dxy.domain.command.task.CreateTaskCommand;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.aggregate.TaskFactory;
import org.dxy.domain.model.vo.TaskType;
import org.dxy.domain.model.vo.id.TaskId;
import org.springframework.stereotype.Component;

/**
 * 初始化盘匣槽位任务创建。
 */
@Component
public class InitializeSlotTaskCreationStrategy implements TaskCreationStrategy {

    @Override
    public boolean supports(TaskType taskType) {
        return taskType == TaskType.INITIALIZE_SLOT;
    }

    @Override
    public Task create(TaskId taskId, CreateTaskCommand command) {
        if (command.magazineId() == null || command.targetSlot() == null) {
            throw new IllegalArgumentException("初始化槽位必须指定盘匣与槽位");
        }
        return TaskFactory.createInitializeSlot(taskId, command.deviceId(),
                command.magazineId(), command.targetSlot());
    }
}
