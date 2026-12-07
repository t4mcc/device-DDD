package org.dxy.domain.command.disc;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.DiscModel;
import org.dxy.domain.model.vo.DiscSideStatus;
import org.dxy.domain.model.vo.SideType;
import org.dxy.domain.model.vo.id.DiscId;

import java.util.List;

/** 命令：批量人工确认光盘型号与盘面介质状态。 */
@Builder
public record ConfirmDiscMediaCommand(
        List<DiscId> discIds,
        DiscModel model,
        DiscSideStatus status,
        SideType side
) implements Command {
}
