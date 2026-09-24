package org.dxy.domain.command.disc;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 命令：登记光盘异常暂态（不触碰 Drive.currentDiscId）
 */
@Builder
public record MarkDiscAbnormalCommand(
        DiscId discId,
        TaskId taskId,
        String reason
) implements Command {
}
