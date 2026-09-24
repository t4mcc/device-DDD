package org.dxy.domain.command.device;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 命令：滚筒旋转对准目标列
 */
@Builder
public record RotateDrumCommand(
        TaskId taskId,
        DeviceId deviceId,
        Integer column
) implements Command {
}
