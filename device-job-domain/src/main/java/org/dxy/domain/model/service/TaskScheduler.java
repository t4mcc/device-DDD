package org.dxy.domain.model.service;

import org.dxy.domain.model.aggregate.Task;

/**
 * @description  调度服务
 * @param
 * @return
 * @date: 2026/1/24 23:42
 * @auther dxy
 */
public interface TaskScheduler {
    boolean canSchedule(Task task);
    void schedule(Task task);
}
