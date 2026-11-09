package org.dxy.domain.command.task;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.MigrateReturnMode;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.FileId;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.model.vo.id.MagazineId;

import org.dxy.domain.model.vo.TaskType;

import java.util.List;

/**
 * 创建任务命令：所有任务类型共用，资源只通过 ID 定位。
 */
@Builder
public record CreateTaskCommand(
        TaskType taskType,
        DeviceId deviceId,
        DiscId discId,
        DriveId driveId,
        MagazineId magazineId,
        DiscPosition targetLocation,
        Integer targetColumn,
        Integer targetLayer,
        Integer targetSlot,
        String requestId,
        LogicalDiscId logicalDiscId,
        List<FileId> fileIds,
        MigrateReturnMode migrateReturnMode
) implements Command {
}
