package org.dxy.domain.command.task;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MagazineId;

import org.dxy.type.constant.TaskType;

/**
 * 创建任务命令：所有任务类型共用。
 */
@Builder
public record CreateTaskCommand(
        TaskType taskType,
        DeviceId deviceId,
        DiscId discId,
        DriveId driveId,
        MagazineId magazineId,
        /** 源位置（取盘/移盘/刻录/扫描/回迁）；为空时回退到显式 discId。 */
        DiscPosition sourceLocation,
        DiscPosition targetLocation,
        Integer targetColumn,
        Integer targetLayer,
        Integer targetSlot
) implements Command {
}
