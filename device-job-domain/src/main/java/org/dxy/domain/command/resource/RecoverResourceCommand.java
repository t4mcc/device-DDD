package org.dxy.domain.command.resource;

import lombok.Builder;

/**
 * @description  资源从故障恢复
 * @date: 2026/1/25 11:27
 * @auther dxy
 */

@Builder
public record RecoverResourceCommand(
        Long resourceId
) {
}
