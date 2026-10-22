package org.dxy.type.vo;

import lombok.Builder;

import java.time.LocalDateTime;

/** 流程实例只读视图。 */
@Builder
public record ProcessInstanceView(
        Long processId,
        String definitionKey,
        String currentState,
        String status,
        String inFlightAction,
        boolean cancelRequested,
        String lastError,
        LocalDateTime lastProgressAt,
        LocalDateTime deadline,
        LocalDateTime updateTime
) {
}
