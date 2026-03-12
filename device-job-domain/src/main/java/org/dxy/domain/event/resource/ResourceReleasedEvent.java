package org.dxy.domain.event.resource;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.ResourceId;
import org.dxy.domain.model.vo.TaskId;

/**
 * @description  资源被释放
 * @param
 * @return 	
 * @date: 2026/1/25 11:10	
 * @auther dxy
 */
@Builder
public record ResourceReleasedEvent(
        /**
         * 被释放的资源唯一标识
         * 表示：是哪一个资源发生了释放行为
         */
        ResourceId resourceId,

        /**
         * 原先占用该资源的任务唯一标识
         * 表示：该资源是从哪个任务中释放出来的
         */
        TaskId taskId
) implements DomainEvent {

}