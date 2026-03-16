package org.dxy.domain.repository;

import org.dxy.domain.model.aggregate.BurnTaskAggregate;
import org.dxy.domain.model.vo.TaskId;

import java.util.Optional;

/**
 * @ description: 刻录任务仓储接口
 * @ author: dxy
 * @ createTime: 2026/3/16 23:03
 */
public interface BurnTaskRepository {
    
    /**
     * 保存刻录任务
     */
    void save(BurnTaskAggregate aggregate);
    
    /**
     * 根据任务ID查找刻录任务
     */
    Optional<BurnTaskAggregate> findById(TaskId taskId);
    
    /**
     * 删除刻录任务
     */
    void delete(TaskId taskId);
}