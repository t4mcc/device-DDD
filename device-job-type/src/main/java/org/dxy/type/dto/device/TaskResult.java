package org.dxy.type.dto.device;

import lombok.Builder;

@Builder
public record TaskResult(
        Long taskId,
        String taskCode,
        String taskType,
        String status,
        String errorCode,
        String errorReason
) {
}
