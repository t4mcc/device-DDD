package org.dxy.domain.command.resource;

import lombok.Builder;
import org.dxy.domain.constant.ResourceType;
import org.dxy.domain.model.vo.ResourceId;

@Builder
public record RegisterResourceCommand(
        ResourceId resourceId,
        ResourceType resourceType
) {
}
