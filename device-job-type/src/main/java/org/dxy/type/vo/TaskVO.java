package org.dxy.type.vo;

import lombok.Builder;

import java.time.LocalDateTime;

/**
 * 任务只读视图：来自 task 表，供任务列表与详情使用。
 */
@Builder
public record TaskVO(
        Long taskId,
        String taskCode,
        String taskType,
        TaskSpecVO spec,
        String status,
        String errorCode,
        String errorReason,
        LocalDateTime createTime,
        LocalDateTime updateTime
) {
}
