package org.dxy.domain.service;

/**
 * @description  调度服务
 * @param
 * @return
 * @date: 2026/1/24 23:42
 * @auther dxy
 */
public interface TaskScheduler {
    boolean canSchedule(TaskAggregate taskAggregate);
    void schedule(TaskAggregate taskAggregate);
}
