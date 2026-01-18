package org.dxy.domain.event;

/**
 * @description 资源下线，不可用
 * @param
 * @return 	
 * @date: 2026/1/18 17:11	
 * @auther dxy
 */
public record ResourceOfflineEvent(
        Long resourceId
) {
}
