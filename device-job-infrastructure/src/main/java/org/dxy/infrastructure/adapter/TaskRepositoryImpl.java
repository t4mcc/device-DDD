package org.dxy.infrastructure.adapter;

import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.port.TaskRepository;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/1/26 21:54
 */
public class TaskRepositoryImpl implements TaskRepository {

    @Override
    public void save(Task task) {

    }

    @Override
    public Task findById(TaskId taskId) {
        return null;
    }
}
