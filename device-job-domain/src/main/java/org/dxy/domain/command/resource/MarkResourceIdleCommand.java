package org.dxy.domain.command.resource;

import lombok.Builder;
/**
 * @description 资源进入空闲状态
 * @date: 2026/1/25 11:27
 * @auther dxy
 */

@Builder
public record MarkResourceIdleCommand(
        Long resourceId
) {
}
