package org.dxy.domain.event.resource;

import lombok.Builder;
import org.dxy.domain.constant.ResourceType;
import org.dxy.domain.model.vo.ResourceId;

@Builder
public record ResourceRegisteredEvent(
        ResourceId resourceId,
        ResourceType resourceType
) {
}
