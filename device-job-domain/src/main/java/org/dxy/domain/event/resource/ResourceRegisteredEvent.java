package org.dxy.domain.event.resource;

import lombok.Builder;
import org.dxy.type.constant.ResourceType;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.ResourceId;

/**
 * @description 资源注册事件 - 新资源被注册到系统中
 * @date 2026/1/25 11:09
 * @author dxy
 */
@Builder
public record ResourceRegisteredEvent(
        ResourceId resourceId,
        ResourceType resourceType
) implements DomainEvent {
}