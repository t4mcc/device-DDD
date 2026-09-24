package org.dxy.domain.command.device;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 命令：释放设备执行权（执行权释放唯一入口）
 */
@Builder
public record ReleaseDeviceLockCommand(
        TaskId taskId
) implements Command {
}
