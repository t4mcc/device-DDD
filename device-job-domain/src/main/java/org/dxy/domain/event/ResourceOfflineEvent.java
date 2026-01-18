package org.dxy.domain.event;

import lombok.Builder;

/**
 * @description 资源下线，不可用
 * @param
 * @return 	
 * @date: 2026/1/18 17:11	
 * @auther dxy
 */
@Builder
public record ResourceOfflineEvent(
        Long resourceId
) {
}
