package org.dxy.domain.command.magazine;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 命令：盘匣槽位释放登记
 */
@Builder
public record ReleaseSlotCommand(
        TaskId taskId,
        MagazineId magazineId,
        Integer slotIndex
) implements Command {
}
