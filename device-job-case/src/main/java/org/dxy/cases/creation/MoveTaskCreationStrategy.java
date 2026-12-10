package org.dxy.cases.creation;

import org.dxy.domain.command.task.CreateTaskCommand;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.aggregate.TaskFactory;
import org.dxy.domain.model.aggregate.spec.MoveTarget;
import org.dxy.domain.model.vo.TaskType;
import org.dxy.domain.model.vo.id.TaskId;
import org.springframework.stereotype.Component;

/**
 * MOVE 任务创建：目标由解析后的盘匣槽位或光驱决定。
 */
@Component
public class MoveTaskCreationStrategy implements TaskCreationStrategy {

    @Override
    public boolean supports(TaskType taskType) {
        return taskType == TaskType.MOVE;
    }

    @Override
    public Task create(TaskId taskId, CreateTaskCommand command) {
        MoveTarget target;
        if (command.magazineId() != null) {
            if (command.targetSlot() == null) {
                throw new IllegalArgumentException("移盘目标槽位不能为空");
            }
            target = new MoveTarget.ToSlot(command.magazineId(), command.targetSlot());
        } else if (command.driveId() != null) {
            target = new MoveTarget.ToDrive(command.driveId());
        } else {
            throw new IllegalArgumentException("移盘必须指定目标盘匣槽位或目标光驱");
        }
        return TaskFactory.createMove(taskId, command.discId(), target);
    }
}
