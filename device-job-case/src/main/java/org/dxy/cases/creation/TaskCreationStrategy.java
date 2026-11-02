package org.dxy.cases.creation;

import org.dxy.domain.command.task.CreateTaskCommand;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.TaskType;

/**
 * 任务创建策略：每类任务一个。
 */
public interface TaskCreationStrategy {

    boolean supports(TaskType taskType);

    Task create(TaskId taskId, CreateTaskCommand command);
}
