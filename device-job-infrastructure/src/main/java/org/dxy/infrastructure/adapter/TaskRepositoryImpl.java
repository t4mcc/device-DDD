package org.dxy.infrastructure.adapter;

import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.TaskRepository;
import org.springframework.stereotype.Repository;

/**
 * @ description: 
 * @ author: dxy 
 * @ createTime: 2026/3/31 0:02 
 */
@Repository
public class TaskRepositoryImpl implements TaskRepository {

    public Task findBurnTaskById(TaskId taskId) {
        return null;
    }

    @Override
    public void saveBurnTask(Task task) {

    }

    @Override
    public void updateBurnTask(Task task) {

    }

    @Override
    public void update(Task task) {

    }

    @Override
    public Task getById(TaskId taskId) {
        return null;
    }

    @Override
    public void save(Task task) {

    }

    @Override
    public Task load(TaskId taskId) {
        return null;
    }
}
