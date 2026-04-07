package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.BurnTask;
import org.dxy.domain.model.vo.TaskId;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/1/25 22:47
 */
public interface TaskRepository {

    BurnTask findBurnTaskById(TaskId taskId);

    void saveBurnTask(BurnTask burnTask);

    void updateBurnTask(BurnTask burnTask);

    void update(BurnTask task);
}
