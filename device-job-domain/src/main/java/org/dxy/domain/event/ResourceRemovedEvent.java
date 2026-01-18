package org.dxy.domain.event;

import lombok.Builder;

/**
 * @description  资源被从资源池移除
 * @param
 * @return
 * @date: 2026/1/18 17:40
 * @auther dxy
 */
@Builder
public record ResourceRemovedEvent(
        Long resourceId
) {
}
