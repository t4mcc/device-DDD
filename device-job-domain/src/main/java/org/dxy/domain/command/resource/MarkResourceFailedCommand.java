package org.dxy.domain.command.resource;

import lombok.Builder;
import org.dxy.domain.model.vo.id.ResourceId;

/**
 * @description 标记资源故障命令 - 资源进入故障状态
 * @date: 2026/1/25 11:27
 * @author dxy
 */
@Builder
public record MarkResourceFailedCommand(
        ResourceId resourceId,
        String failureReason
) {
}
