package org.dxy.cases.scheduling.strategy;

import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.TaskType;

/**
 * 任务执行策略：按任务类型启动对应业务流程。
 */
public interface TaskExecutionStrategy {

    boolean supports(TaskType taskType);

    void execute(Task task);
}
