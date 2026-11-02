package org.dxy.cases.execution;

import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.TaskType;

/**
 * 统一任务执行器：所有任务类型使用同一契约。
 */
public interface TaskExecutor {

    boolean supports(TaskType taskType);

    void execute(Task task);
}
