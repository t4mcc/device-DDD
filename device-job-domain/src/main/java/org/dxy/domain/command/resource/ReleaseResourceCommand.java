package org.dxy.domain.command.resource;

import lombok.Builder;
import org.dxy.domain.model.vo.id.ResourceId;

/**
 * @description 释放资源命令 - 释放被占用的资源
 * @date: 2026/1/25 11:22
 * @author dxy
 */
@Builder
public record ReleaseResourceCommand(
        ResourceId resourceId
) {
}
