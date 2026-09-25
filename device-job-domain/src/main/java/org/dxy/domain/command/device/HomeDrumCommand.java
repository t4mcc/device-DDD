package org.dxy.domain.command.device;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.TaskId;

/** 命令：转筒归位到默认列（维护/复位） */
@Builder
public record HomeDrumCommand(
        TaskId taskId,
        DeviceId deviceId
) implements Command {
}
