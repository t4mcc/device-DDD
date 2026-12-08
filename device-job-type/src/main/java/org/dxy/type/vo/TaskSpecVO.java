package org.dxy.type.vo;

import lombok.Builder;

import java.util.Map;

/**
 * 任务参数视图：类型 + 扁平参数键值。
 */
@Builder
public record TaskSpecVO(
        String type,
        Map<String, Object> params
) {
}
