package org.dxy.type.vo;

import lombok.Builder;

import java.time.LocalDateTime;

/** 补偿日志只读视图。 */
@Builder
public record CompensationEntryView(
        String action,
        LocalDateTime completedAt
) {
}
