package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/1/25 22:47
 */
public interface TaskRepository {

    void saveBurnTask(Task task);

    void updateBurnTask(Task task);

    void update(Task task);

    Task getById(TaskId taskId);

    void save(Task task);

    Task load(TaskId taskId);
}
