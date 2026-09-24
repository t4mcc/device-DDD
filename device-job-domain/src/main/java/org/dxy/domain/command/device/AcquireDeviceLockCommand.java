package org.dxy.domain.command.device;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 命令：申请设备执行权（设备级软件互斥）
 */
@Builder
public record AcquireDeviceLockCommand(
        TaskId taskId,
        DeviceId deviceId
) implements Command {
}
