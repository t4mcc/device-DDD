package org.dxy.domain.event;

import lombok.Builder;

/**
 * @description  资源故障，不能执行任务(机械手硬件故障、异常报警)
 * @param
 * @return 	
 * @date: 2026/1/18 17:13	
 * @auther dxy
 */
@Builder
public record ResourceFaultEvent(
        Long resourceId
) {
}
