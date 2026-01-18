package org.dxy.domain.event;

/**
 * @description  资源空闲，可接收任务
 * @date: 2026/1/18 17:11
 * @auther dxy
 */
public record ResourceIdleEvent(
        Long resourceId
) {
}
