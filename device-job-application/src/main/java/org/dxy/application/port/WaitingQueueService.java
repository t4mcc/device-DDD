package org.dxy.application.port;

import org.dxy.domain.model.vo.id.TaskId;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/3/20 22:54
 */
public interface WaitingQueueService {

    void enqueue(TaskId taskId);
}
