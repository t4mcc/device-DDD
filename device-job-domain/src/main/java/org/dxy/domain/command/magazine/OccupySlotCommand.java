package org.dxy.domain.command.magazine;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 命令：盘匣槽位占用登记
 */
@Builder
public record OccupySlotCommand(
        TaskId taskId,
        MagazineId magazineId,
        Integer slotIndex,
        DiscId discId
) implements Command {
}
