package org.dxy.domain.command.task;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.ResourceId;
import org.dxy.domain.model.vo.TaskId;

/**
 * @description 分配任务命令 - 任务已成功分配执行资源（如光驱/工位/设备）
 * @date: 2026/1/25 11:27
 * @author dxy
 */
@Builder
public record AssignTaskCommand(
        TaskId taskId,
        ResourceId resourceId
) implements Command {
}