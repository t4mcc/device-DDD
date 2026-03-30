package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.BurnTaskAggregate;
import org.dxy.domain.model.vo.TaskId;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/1/25 22:47
 */
public interface TaskRepository {

    BurnTaskAggregate findBurnTaskById(TaskId taskId);

    void saveBurnTask(BurnTaskAggregate burnTaskAggregate);

    void updateBurnTask(BurnTaskAggregate burnTaskAggregate);
}
