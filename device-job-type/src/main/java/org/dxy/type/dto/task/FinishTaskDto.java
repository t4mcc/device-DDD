package org.dxy.type.dto.task;

import lombok.Data;

/**
 * @description 完成任务DTO
 * @author dxy
 * @createTime 2026/1/25 22:36
 */
@Data
public class FinishTaskDto {
    private Long taskId;
    private String result;
}