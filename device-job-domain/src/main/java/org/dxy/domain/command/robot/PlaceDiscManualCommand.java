package org.dxy.domain.command.robot;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.LocationType;

/**
 * 命令：机械手放置当前携带的光盘（操作员/维护手动控制）。
 * <p>DRIVE 时 targetRef 为光驱ID；SLOT 时按光盘原位归还（targetRef 忽略）。</p>
 */
@Builder
public record PlaceDiscManualCommand(
        /** 设备ID */
        DeviceId deviceId,
        /** 任务ID（人工手动为空） */
        TaskId taskId,
        /** 机械手ID */
        RobotId robotId,
        /** 目标类型：DRIVE（交盘到光驱）/ SLOT（归还盘匣） */
        LocationType targetType,
        /** 目标引用：DRIVE 时为光驱ID */
        Long targetRef
) implements Command {
}
