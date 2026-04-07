package org.dxy.infrastructure.adapter;

import org.dxy.domain.model.aggregate.BurnTask;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.port.repository.TaskRepository;
import org.springframework.stereotype.Repository;

/**
 * @ description: 
 * @ author: dxy 
 * @ createTime: 2026/3/31 0:02 
 */
@Repository
public class TaskRepositoryImpl implements TaskRepository {

    @Override
    public BurnTask findBurnTaskById(TaskId taskId) {
        return null;
    }

    @Override
    public void saveBurnTask(BurnTask burnTask) {

    }

    @Override
    public void updateBurnTask(BurnTask burnTask) {

    }
}
