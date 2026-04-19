package org.dxy.type.dto.task;

import lombok.Data;

/**
 * @description 重试任务DTO
 * @author dxy
 * @createTime 2026/1/25 22:36
 */
@Data
public class RetryTaskDto {
    private Long taskId;
    private String retryReason;
    private Integer maxRetryCount;
}