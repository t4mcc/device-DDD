package org.dxy.domain.command.task;

import lombok.Builder;
import org.dxy.domain.constant.TaskType;
import org.dxy.domain.model.vo.ResourceRequirement;

import java.util.List;

/**
 * @description 创建任务命令 - 任务实体被创建，进入系统，但尚未参与调度
 * @date: 2026/1/25 11:27
 * @author dxy
 */
@Builder
public record CreateTaskCommand(
        String taskName,
        String taskDescription,
        TaskType taskType,
        List<ResourceRequirement> customResourceRequirements // 可选，允许用户覆盖
) {
}