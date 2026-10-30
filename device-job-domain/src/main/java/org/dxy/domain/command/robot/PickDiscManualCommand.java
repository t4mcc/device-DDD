package org.dxy.domain.command.robot;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 命令：机械手从指定列/层/盘匣/盘位抓取光盘（操作员/维护手动控制）；机械手由 deviceId 标识
 */
@Builder
public record PickDiscManualCommand(
        /** 设备ID */
        DeviceId deviceId,
        /** 任务ID（人工手动为空） */
        TaskId taskId,
        /** 列（1 基） */
        Integer column,
        /** 层（1 基） */
        Integer layer,
        /** 层内盘匣位（1 基） */
        Integer magazineSlot,
        /** 盘匣内光盘槽位（1 基） */
        Integer discSlot
) implements Command {
}
