package org.dxy.type.dto.task;

import lombok.Data;

/**
 * @description 调度任务DTO
 * @author dxy
 * @createTime 2026/1/25 22:36
 */
@Data
public class ScheduleTaskDto {
    private Long taskId;
    private Integer priority;
}