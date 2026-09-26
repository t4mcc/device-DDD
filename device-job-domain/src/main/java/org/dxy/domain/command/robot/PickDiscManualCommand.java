package org.dxy.domain.command.robot;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 命令：机械手从指定列/层/盘匣抓取光盘（操作员/维护手动控制）。
 * <p>抓取哪张盘由应用层按位置解析（该盘匣内首个在库光盘）。</p>
 */
@Builder
public record PickDiscManualCommand(
        /** 设备ID */
        DeviceId deviceId,
        /** 任务ID（人工手动为空） */
        TaskId taskId,
        /** 机械手ID */
        RobotId robotId,
        /** 列（1 基） */
        Integer column,
        /** 层（1 基） */
        Integer layer,
        /** 盘匣（1 基，同层自上而下） */
        Integer slot
) implements Command {
}
