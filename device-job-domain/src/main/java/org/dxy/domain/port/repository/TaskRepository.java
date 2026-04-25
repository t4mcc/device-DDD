package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.BurnTask;
import org.dxy.domain.model.vo.TaskId;

import java.util.Optional;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/1/25 22:47
 */
public interface TaskRepository {

    void saveBurnTask(BurnTask burnTask);

    void updateBurnTask(BurnTask burnTask);

    void update(BurnTask task);

    BurnTask getById(TaskId taskId);

    void save(BurnTask task);

    BurnTask load(TaskId taskId);
}
