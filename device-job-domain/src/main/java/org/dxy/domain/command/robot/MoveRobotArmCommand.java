package org.dxy.domain.command.robot;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 命令：机械手 Z 轴移动到目标盘匣（操作员/维护手动控制，空手或携盘均可）；机械手由 deviceId 标识
 */
@Builder
public record MoveRobotArmCommand(
        /** 设备ID */
        DeviceId deviceId,
        /** 任务ID（人工手动为空） */
        TaskId taskId,
        /** 目标层（1 基） */
        Integer layer,
        /** 层内盘匣位（1 基） */
        Integer magazineSlot
) implements Command {
}
