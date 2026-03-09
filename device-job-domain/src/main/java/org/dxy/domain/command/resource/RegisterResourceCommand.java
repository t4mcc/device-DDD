package org.dxy.domain.command.resource;

import lombok.Builder;
import org.dxy.type.constant.ResourceType;

@Builder
public record RegisterResourceCommand(
        ResourceType resourceType
) {
}
