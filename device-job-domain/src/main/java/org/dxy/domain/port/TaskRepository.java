package org.dxy.domain.port;

import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.TaskId;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/1/25 22:47
 */
public interface TaskRepository {

    void save(Task task);

    Task findById(TaskId taskId);
}
