package org.dxy.domain.command.task;

import lombok.Builder;
import org.dxy.domain.model.vo.TaskId;

/**
 * @description 完成任务命令 - 任务成功执行完成，产出结果
 * @date: 2026/1/25 11:27
 * @author dxy
 */
@Builder
public record FinishTaskCommand(
        TaskId taskId,
        String result
) {
}