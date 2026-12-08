package org.dxy.type.vo;

import lombok.Builder;

import java.util.List;

/**
 * 任务分页视图。
 */
@Builder
public record TaskPageVO(
        List<TaskVO> items,
        long total,
        long page,
        long size
) {
}
