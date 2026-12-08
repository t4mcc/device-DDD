package org.dxy.type.vo;

import lombok.Builder;

/**
 * 任务状态汇总视图。
 */
@Builder
public record TaskSummaryVO(
        long total,
        long pending,
        long running,
        long success,
        long failed,
        long cancelled
) {
}
