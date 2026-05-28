package org.dxy.domain.command.compose;

import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.constant.TaskType;

import java.util.List;

/**
 * @ description: 创建设备命令 - 为综合任务添加设备、光驱列表、光盘列表信息
 * @ author: dxy
 */
public record CreateDeviceCommand(
        TaskId taskId,
        DeviceId deviceId,           // 单个设备ID
        List<DriveId> driveIds,      // 多个光驱ID
        List<DiscId> discIds,        // 多个光盘ID
        TaskType taskType
) implements Command {
}
