package org.dxy.domain.command.robot;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 命令：机械手 Z 轴移动到目标盘匣（操作员/维护手动控制，空手或携盘均可）。
 * <p>机械手上下移动的最小粒度是**盘匣**：同层 5 个盘匣垂直层叠，
 * 由 (layer, slot) 共同确定 Z 位置。</p>
 */
@Builder
public record MoveRobotArmCommand(
        /** 设备ID */
        DeviceId deviceId,
        /** 任务ID（人工手动为空） */
        TaskId taskId,
        /** 机械手ID */
        RobotId robotId,
        /** 目标层（1 基） */
        Integer layer,
        /** 目标盘匣（1 基，同层自上而下） */
        Integer slot
) implements Command {
}
