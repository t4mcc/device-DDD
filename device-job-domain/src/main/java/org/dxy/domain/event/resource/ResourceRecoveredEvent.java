package org.dxy.domain.event.resource;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.ResourceId;

/**
 * @description  资源从故障恢复
 * @param
 * @return 	
 * @date: 2026/1/25 11:10	
 * @auther dxy
 */
@Builder
public record ResourceRecoveredEvent(
        ResourceId resourceId
) implements DomainEvent {

}
