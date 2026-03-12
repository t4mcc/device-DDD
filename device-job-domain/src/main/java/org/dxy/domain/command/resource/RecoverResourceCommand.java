package org.dxy.domain.command.resource;

import lombok.Builder;
import org.dxy.domain.model.vo.id.ResourceId;

/**
 * @description 资源恢复命令 - 资源从故障状态恢复
 * @date: 2026/1/25 11:27
 * @author dxy
 */
@Builder
public record RecoverResourceCommand(
        ResourceId resourceId
) {
}
