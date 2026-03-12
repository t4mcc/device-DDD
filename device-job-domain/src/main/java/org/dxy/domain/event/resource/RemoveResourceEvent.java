package org.dxy.domain.event.resource;

import lombok.Builder;
import org.dxy.domain.model.vo.id.ResourceId;

@Builder
public record RemoveResourceEvent(
        ResourceId resourceId
) {
}
