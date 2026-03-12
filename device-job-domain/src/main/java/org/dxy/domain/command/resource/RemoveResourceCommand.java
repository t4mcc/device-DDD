package org.dxy.domain.command.resource;

import lombok.Builder;
import org.dxy.domain.model.vo.id.ResourceId;

@Builder
public record RemoveResourceCommand(
        ResourceId resourceId
) {
}
