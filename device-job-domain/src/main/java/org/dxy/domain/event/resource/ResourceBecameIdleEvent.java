package org.dxy.domain.event.resource;


import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.ResourceId;

/**
 * @description  资源进入空闲状态
 * @param
 * @return 	
 * @date: 2026/1/25 11:09	
 * @auther dxy
 */
@Builder
public record ResourceBecameIdleEvent(
        ResourceId resourceId
) implements DomainEvent {

}
