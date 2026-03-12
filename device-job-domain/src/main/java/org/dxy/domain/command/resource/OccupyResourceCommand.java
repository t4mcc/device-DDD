package org.dxy.domain.command.resource;

import lombok.Builder;
import org.dxy.domain.model.vo.id.ResourceId;
import org.dxy.domain.model.vo.TaskId;

/**
 * @description 占用资源命令 - 资源被某个任务占用了
 * @date: 2026/1/25 11:27
 * @author dxy
 */
@Builder
public record OccupyResourceCommand(
        ResourceId resourceId,
        TaskId taskId
) {
}
