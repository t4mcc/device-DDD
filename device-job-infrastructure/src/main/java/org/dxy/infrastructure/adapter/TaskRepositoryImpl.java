package org.dxy.infrastructure.adapter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.api.po.TaskPO;
import org.dxy.application.port.TaskPort;
import org.dxy.domain.constant.TaskStatus;
import org.dxy.domain.model.aggregate.TaskAggregate;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.port.TaskRepository;
import org.dxy.infrastructure.converter.TaskConverter;
import org.dxy.infrastructure.persistent.service.TaskService;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.stream.Collectors;

/**
 * @description 数据库实现的任务仓储
 * @author dxy
 * @createTime 2026/1/28 23:07
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class TaskRepositoryImpl implements TaskRepository {
    
    private final TaskService taskService;

    @Override
    public void save(TaskAggregate taskAggregate) {
        try {
            TaskPO taskPO = TaskConverter.toTaskPO(taskAggregate);
            
            if (taskPO.getId() == null) {
                boolean success = taskService.save(taskPO);
                if (success && taskPO.getId() != null) {
                    // 更新领域对象的ID
                    taskAggregate.setId(TaskId.of(taskPO.getId()));
                }
            } else {
                taskService.updateById(taskPO);
            }
            
            log.debug("保存任务成功: {}", taskAggregate.getId() != null ? taskAggregate.getId().getValue() : "new");
        } catch (Exception e) {
            log.error("保存任务失败: {}", taskAggregate.getId() != null ? taskAggregate.getId().getValue() : "null", e);
            throw new RuntimeException("保存任务失败", e);
        }
    }

    @Override
    public TaskAggregate findById(TaskId taskId) {
        try {
            TaskPO taskPO = taskService.getById(taskId.getValue());
            
            if (taskPO == null) {
                log.warn("未找到任务: {}", taskId.getValue());
                return null;
            }
            
            TaskAggregate taskAggregate = TaskConverter.toTask(taskPO);
            log.debug("查找任务成功: {}", taskId.getValue());
            return taskAggregate;
        } catch (Exception e) {
            log.error("查找任务失败: {}", taskId.getValue(), e);
            throw new RuntimeException("查找任务失败", e);
        }
    }
    
    /**
     * 根据状态查找任务列表
     */
    public List<TaskAggregate> findByStatus(TaskStatus status) {
        LambdaQueryWrapper<TaskPO> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(TaskPO::getStatus, status.name());
        
        List<TaskPO> taskPOs = taskService.list(queryWrapper);
        return taskPOs.stream()
                .map(TaskConverter::toTask)
                .collect(Collectors.toList());
    }
    
    /**
     * 删除任务
     */
    public boolean delete(TaskId taskId) {
        try {
            boolean deleted = taskService.removeById(taskId.getValue());
            log.debug("删除任务: {}, 结果: {}", taskId.getValue(), deleted);
            return deleted;
        } catch (Exception e) {
            log.error("删除任务失败: {}", taskId.getValue(), e);
            return false;
        }
    }
    
    /**
     * 获取任务总数
     */
    public long count() {
        return taskService.count();
    }
    
    /**
     * 根据状态统计任务数量
     */
    public long countByStatus(TaskStatus status) {
        LambdaQueryWrapper<TaskPO> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(TaskPO::getStatus, status.name());
        return taskService.count(queryWrapper);
    }
}
