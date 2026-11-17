package org.dxy.domain.command.disc;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.DiscModel;
import org.dxy.domain.model.vo.DiscStatus;
import org.dxy.domain.model.vo.id.DiscId;

import java.util.List;

/** 命令：批量人工确认光盘介质信息。 */
@Builder
public record ConfirmDiscMediaCommand(
        List<DiscId> discIds,
        DiscModel model,
        DiscStatus status
) implements Command {
}
