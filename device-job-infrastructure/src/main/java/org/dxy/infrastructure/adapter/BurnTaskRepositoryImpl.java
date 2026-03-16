package org.dxy.infrastructure.adapter;

import org.dxy.domain.model.aggregate.BurnTaskAggregate;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.repository.BurnTaskRepository;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * @ description: 刻录任务仓储实现
 * @ author: dxy
 * @ createTime: 2026/3/16 23:13
 */
@Repository
public class BurnTaskRepositoryImpl implements BurnTaskRepository {
    
    // 简单的内存存储，实际项目中应该使用数据库
    private final Map<String, BurnTaskAggregate> storage = new HashMap<>();
    
    @Override
    public void save(BurnTaskAggregate aggregate) {
//        storage.put(aggregate.getTaskId().getValue(), aggregate);
    }
    
    @Override
    public Optional<BurnTaskAggregate> findById(TaskId taskId) {
        return Optional.ofNullable(storage.get(taskId.getValue()));
    }
    
    @Override
    public void delete(TaskId taskId) {
        storage.remove(taskId.getValue());
    }
}