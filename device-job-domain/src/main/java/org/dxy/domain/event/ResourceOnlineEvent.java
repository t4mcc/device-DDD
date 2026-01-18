package org.dxy.domain.event;

import lombok.Builder;

/**
 * @description  资源上线，变为可用状态
 * @param
 * @return 	
 * @date: 2026/1/18 17:12	
 * @auther dxy
 */
@Builder
public record ResourceOnlineEvent(
        Long resourceId
) {
}
