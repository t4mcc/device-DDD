package org.dxy.type.vo;

import lombok.Builder;

import java.util.List;

/**
 * 任务详情视图：任务字段 + 所属流程记录。
 */
@Builder
public record TaskDetailVO(
        TaskVO task,
        List<ProcessVO> processes
) {
}
