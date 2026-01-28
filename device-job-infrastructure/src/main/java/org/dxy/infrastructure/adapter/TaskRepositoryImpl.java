package org.dxy.infrastructure.adapter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.constant.TaskStatus;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.port.TaskRepository;
import org.dxy.infrastructure.persistent.service.ResourceService;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Repository;

/**
 * @description Redis实现的任务仓储
 * @author dxy
 * @createTime 2026/1/26 21:54
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class TaskRepositoryImpl implements TaskRepository {
    private final ResourceService resourceService;
    private final RedisTemplate<String, String> redisTemplate;
    private final ObjectMapper objectMapper;
    
    private static final String TASK_KEY_PREFIX = "task:";
    private static final String TASK_STATUS_INDEX_PREFIX = "task:status:";
    private static final String TASK_COUNTER_KEY = "task:counter";

    @Override
    public void save(Task task) {
        try {
            // 如果是新任务且没有ID，生成一个ID
            if (task.getId() == null) {
                Long taskId = redisTemplate.opsForValue().increment(TASK_COUNTER_KEY);
                task.setId(TaskId.of(taskId));
            }
            
            String taskKey = TASK_KEY_PREFIX + task.getId().getValue();
            String taskJson = objectMapper.writeValueAsString(task);
            
            // 保存任务数据
            redisTemplate.opsForValue().set(taskKey, taskJson);
            
            // 更新状态索引
            updateStatusIndex(task);
            
            log.debug("保存任务成功: {}", task.getId().getValue());
        } catch (JsonProcessingException e) {
            log.error("保存任务失败: {}", task.getId() != null ? task.getId().getValue() : "null", e);
            throw new RuntimeException("保存任务失败", e);
        }
    }

    @Override
    public Task findById(TaskId taskId) {
        try {
            String taskKey = TASK_KEY_PREFIX + taskId.getValue();
            String taskJson = redisTemplate.opsForValue().get(taskKey);
            
            if (taskJson == null) {
                log.warn("未找到任务: {}", taskId.getValue());
                return null;
            }
            
            Task task = objectMapper.readValue(taskJson, Task.class);
            log.debug("查找任务成功: {}", taskId.getValue());
            return task;
        } catch (JsonProcessingException e) {
            log.error("反序列化任务失败: {}", taskId.getValue(), e);
            throw new RuntimeException("查找任务失败", e);
        }
    }
    
    /**
     * 根据状态查找任务列表
     */
    public java.util.List<Task> findByStatus(TaskStatus status) {
        String statusKey = TASK_STATUS_INDEX_PREFIX + status.name();
        java.util.Set<String> taskIds = redisTemplate.opsForSet().members(statusKey);
        
        if (taskIds == null || taskIds.isEmpty()) {
            return java.util.List.of();
        }
        
        return taskIds.stream()
                .map(taskIdStr -> findById(TaskId.of(Long.parseLong(taskIdStr))))
                .filter(task -> task != null && task.getStatus() == status)
                .collect(java.util.stream.Collectors.toList());
    }
    
    /**
     * 删除任务
     */
    public boolean delete(TaskId taskId) {
        try {
            String taskKey = TASK_KEY_PREFIX + taskId.getValue();
            
            // 先获取任务以清理索引
            Task task = findById(taskId);
            if (task != null) {
                cleanupStatusIndex(task);
            }
            
            // 删除任务数据
            Boolean deleted = redisTemplate.delete(taskKey);
            
            log.debug("删除任务: {}, 结果: {}", taskId.getValue(), deleted);
            return Boolean.TRUE.equals(deleted);
        } catch (Exception e) {
            log.error("删除任务失败: {}", taskId.getValue(), e);
            return false;
        }
    }
    
    /**
     * 获取任务总数
     */
    public long count() {
        String pattern = TASK_KEY_PREFIX + "*";
        java.util.Set<String> keys = redisTemplate.keys(pattern);
        return keys != null ? keys.size() : 0;
    }
    
    /**
     * 根据状态统计任务数量
     */
    public long countByStatus(TaskStatus status) {
        String statusKey = TASK_STATUS_INDEX_PREFIX + status.name();
        Long count = redisTemplate.opsForSet().size(statusKey);
        return count != null ? count : 0;
    }
    
    private void updateStatusIndex(Task task) {
        String taskIdStr = task.getId().getValue().toString();
        TaskStatus status = task.getStatus();
        
        // 清理旧的状态索引
        cleanupStatusIndex(task);
        
        // 添加新的状态索引
        String statusKey = TASK_STATUS_INDEX_PREFIX + status.name();
        redisTemplate.opsForSet().add(statusKey, taskIdStr);
    }
    
    private void cleanupStatusIndex(Task task) {
        String taskIdStr = task.getId().getValue().toString();
        
        // 从所有状态索引中移除
        for (TaskStatus status : TaskStatus.values()) {
            String statusKey = TASK_STATUS_INDEX_PREFIX + status.name();
            redisTemplate.opsForSet().remove(statusKey, taskIdStr);
        }
    }
}
