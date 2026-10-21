package org.dxy.domain.command.task;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

/**
 * 命令：创建装盘任务（光盘 → 光驱）。
 * <p>只表达"哪张盘进哪个光驱"；任务 ID 由应用层生成，源位置由光盘台账解析。</p>
 */
@Builder
public record CreateMoveTaskCommand(
        DiscId discId,
        DriveId targetDriveId
) implements Command {
}
