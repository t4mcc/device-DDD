package org.dxy.type.dto.device;

import lombok.Builder;

@Builder
public record TaskResult(
        Long taskId,
        String taskType,
        String status,
        String errorCode,
        String errorReason
) {
}
