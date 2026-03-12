package org.dxy.domain.event.resource;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.ResourceId;
import org.dxy.domain.model.vo.TaskId;

/**
 * @description  资源被某个任务占用了
 * @param
 * @return
 * @date: 2026/1/25 11:07
 * @auther dxy
 */
@Builder
public record ResourceOccupiedEvent(
        ResourceId resourceId,
        TaskId taskId
) implements DomainEvent {

}
