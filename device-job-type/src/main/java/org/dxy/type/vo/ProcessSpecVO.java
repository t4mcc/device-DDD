package org.dxy.type.vo;

import lombok.Builder;

import java.util.Map;

/**
 * 流程参数视图：类型 + 扁平参数键值。
 */
@Builder
public record ProcessSpecVO(
        String type,
        Map<String, Object> params
) {
}
