package org.dxy.type.dto.device;

import java.util.List;

/**
 * 批量启用/禁用盘面请求。
 *
 * @param sideIds 盘面标识
 * @param enabled true 启用；false 禁用
 */
public record SetDiscSidesEnabledRequest(
        List<Long> sideIds,
        Boolean enabled
) {
}
