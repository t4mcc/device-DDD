package org.dxy.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * @description 系统状态DTO
 * @author dxy
 * @createTime 2026/1/28 23:15
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SystemStatusDto {
    
    /**
     * 总任务数
     */
    private Long totalTasks;
    
    /**
     * 按状态分组的任务数量
     */
    private Map<String, Long> tasksByStatus;
    
    /**
     * 按类型分组的空闲资源数量
     */
    private Map<String, Long> idleResourcesByType;
    
    /**
     * 总资源数
     */
    private Long totalResources;
    
    /**
     * 按状态分组的资源数量
     */
    private Map<String, Long> resourcesByStatus;
    
    /**
     * 总事件数
     */
    private Long totalEvents;
}