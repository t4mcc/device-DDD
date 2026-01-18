package org.dxy.domain.event;

/**
 * @description  资源上线，变为可用状态
 * @param
 * @return 	
 * @date: 2026/1/18 17:12	
 * @auther dxy
 */
public record ResourceOnlineEvent(
        Long resourceId
) {
}
