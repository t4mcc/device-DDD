package org.dxy.domain.event.resource;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.ResourceId;

/**
 * @description 资源移除事件 - 资源从系统中被移除
 * @date 2026/1/25 11:09
 * @author dxy
 */
@Builder
public record ResourceRemovedEvent(
        ResourceId resourceId
) implements DomainEvent {
}