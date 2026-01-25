package org.dxy.domain.port;

import org.dxy.domain.model.aggregate.Task;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/1/25 22:47
 */
public interface TaskRepository {

    void save(Task task);
}
