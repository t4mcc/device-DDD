package org.dxy.domain.port;

import org.dxy.domain.model.aggregate.BurnTaskAggregate;
import org.dxy.domain.model.aggregate.TaskAggregate;
import org.dxy.domain.model.vo.TaskId;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/1/25 22:47
 */
public interface TaskRepository {

    void save(TaskAggregate taskAggregate);

    TaskAggregate findById(TaskId taskId);

//    BurnTaskAggregate load(TaskId taskId);
}
