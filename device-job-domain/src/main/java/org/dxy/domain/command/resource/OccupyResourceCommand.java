package org.dxy.domain.command.resource;

import lombok.Builder;
/**
 * @description  资源被某个任务占用了
 * @date: 2026/1/25 11:27
 * @auther dxy
 */

@Builder
public record OccupyResourceCommand(
        Long resourceId,
        Long taskId
) {
}
