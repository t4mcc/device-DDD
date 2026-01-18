package org.dxy.domain.event;

import lombok.Builder;

/**
 * @description  资源空闲，可接收任务
 * @date: 2026/1/18 17:11
 * @auther dxy
 */
@Builder
public record ResourceIdleEvent(
        Long resourceId
) {
}
