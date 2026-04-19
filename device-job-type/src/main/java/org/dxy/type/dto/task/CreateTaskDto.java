package org.dxy.type.dto.task;

import lombok.Data;

/**
 * @description 创建任务DTO
 * @author dxy
 * @createTime 2026/1/25 22:36
 */
@Data
public class CreateTaskDto {
    private String taskName;
    private String taskDescription;
    private String taskType;
}
