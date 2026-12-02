package org.dxy.cases.scheduling.resource;

import org.dxy.domain.model.vo.TaskType;

/**
 * 任务资源选择策略。
 */
public interface TaskResourceStrategy {

    boolean supports(TaskType taskType);
}
