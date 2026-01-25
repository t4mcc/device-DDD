package org.dxy.domain.command.resource;

import lombok.Builder;

/**
 * @ description: 释放资源
 * @ author: dxy
 * @ createTime: 2026/1/25 11:22
 */
@Builder
public record ReleaseResourceCommand(
        Long resourceId
) {

}
