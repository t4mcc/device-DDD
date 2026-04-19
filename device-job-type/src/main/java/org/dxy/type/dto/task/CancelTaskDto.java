package org.dxy.type.dto.task;

import lombok.Data;

/**
 * @description 取消任务DTO
 * @author dxy
 * @createTime 2026/1/25 22:36
 */
@Data
public class CancelTaskDto {
    private Long taskId;
    private String cancelReason;
}