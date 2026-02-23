package org.dxy.application.service.query;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.api.po.ResourcePO;
import org.dxy.api.po.TaskPO;
import org.dxy.api.vo.SystemStatusVo;
import org.dxy.domain.constant.ResourceStatus;
import org.dxy.domain.constant.ResourceType;
import org.dxy.domain.constant.TaskStatus;
import org.dxy.infrastructure.persistent.service.EventService;
import org.dxy.infrastructure.persistent.service.ResourceService;
import org.dxy.infrastructure.persistent.service.TaskService;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * @description 系统状态服务
 * @author dxy
 * @createTime 2026/1/28 23:16
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SystemStatusQueryService {
    
//    private final TaskPort taskPort;
//    private final ResourcePort resourcePort;
//    private final EventPort eventService;

    private final TaskService taskService;
    private final ResourceService resourceService;
    private final EventService eventService;
    
    /**
     * 获取系统状态
     */
    public SystemStatusVo getSystemStatus() {
        try {
            // 获取任务统计
            Long totalTasks = taskService.count();
            Map<String, Long> tasksByStatus = getTasksByStatus();
            
            // 获取资源统计
            Long totalResources = resourceService.count();
            Map<String, Long> resourcesByStatus = getResourcesByStatus();
            Map<String, Long> idleResourcesByType = getIdleResourcesByType();
            
            // 获取事件统计
            Long totalEvents = eventService.count();
            
            return SystemStatusVo.builder()
                    .totalTasks(totalTasks)
                    .tasksByStatus(tasksByStatus)
                    .totalResources(totalResources)
                    .resourcesByStatus(resourcesByStatus)
                    .idleResourcesByType(idleResourcesByType)
                    .totalEvents(totalEvents)
                    .build();
                    
        } catch (Exception e) {
            log.error("获取系统状态失败", e);
            return SystemStatusVo.builder()
                    .totalTasks(0L)
                    .tasksByStatus(new HashMap<>())
                    .totalResources(0L)
                    .resourcesByStatus(new HashMap<>())
                    .idleResourcesByType(new HashMap<>())
                    .totalEvents(0L)
                    .build();
        }
    }
    
    /**
     * 按状态统计任务数量
     */
    private Map<String, Long> getTasksByStatus() {
        Map<String, Long> result = new HashMap<>();

        for (TaskStatus status : TaskStatus.values()) {
            LambdaQueryWrapper<TaskPO> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(TaskPO::getStatus, status.name());
            long count = taskService.count(queryWrapper);
            result.put(status.name(), count);
        }

        return result;
//        return taskPort.countByStatus();
    }
    
    /**
     * 按状态统计资源数量
     */
    private Map<String, Long> getResourcesByStatus() {
        Map<String, Long> result = new HashMap<>();

        for (ResourceStatus status : ResourceStatus.values()) {
            LambdaQueryWrapper<ResourcePO> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(ResourcePO::getStatus, status.name());
            long count = resourceService.count(queryWrapper);
            result.put(status.name(), count);
        }

        return result;

//        return resourcePort.countByStatus();
    }
    
    /**
     * 按类型统计空闲资源数量
     */
    private Map<String, Long> getIdleResourcesByType() {
        Map<String, Long> result = new HashMap<>();

        for (ResourceType type : ResourceType.values()) {
            LambdaQueryWrapper<ResourcePO> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(ResourcePO::getResourceType, type.name())
                       .eq(ResourcePO::getStatus, ResourceStatus.IDLE.name());
            long count = resourceService.count(queryWrapper);
            result.put(type.name(), count);
        }
        return result;

//        return resourcePort.countByType();

    }
    
    /**
     * 清空所有测试数据
     */
    public void clearAllData() {
        try {
            log.info("开始清空所有测试数据...");
            
            // 清空任务数据
            taskService.remove(new LambdaQueryWrapper<>());
//            taskPort.clearAll();
            log.info("清空任务数据完成");
            
            // 清空资源数据
            resourceService.remove(new LambdaQueryWrapper<>());
//            resourcePort.clearAll();
            log.info("清空资源数据完成");
            
            // 清空事件数据
            eventService.remove(new LambdaQueryWrapper<>());
//            eventService.clearAll();
            log.info("清空事件数据完成");
            
            log.info("所有测试数据清空完成");
        } catch (Exception e) {
            log.error("清空测试数据失败", e);
            throw new RuntimeException("清空测试数据失败: " + e.getMessage());
        }
    }
}