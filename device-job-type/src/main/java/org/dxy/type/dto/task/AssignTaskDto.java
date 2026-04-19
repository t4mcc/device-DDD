package org.dxy.type.dto.task;

import lombok.Data;

/**
 * @description 分配任务DTO
 * @author dxy
 * @createTime 2026/1/25 22:36
 */
@Data
public class AssignTaskDto {
    private Long taskId;
    private Long resourceId;
}