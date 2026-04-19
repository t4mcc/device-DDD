package org.dxy.type.dto.task;

import lombok.Data;

/**
 * @description 任务失败DTO
 * @author dxy
 * @createTime 2026/1/25 22:36
 */
@Data
public class FailTaskDto {
    private Long taskId;
    private String errorMessage;
    private String errorCode;
}