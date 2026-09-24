package org.dxy.domain.command.disc;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DiscId;

/**
 * 命令：人工恢复异常光盘
 */
@Builder
public record RecoverDiscCommand(
        DiscId discId,
        DiscPosition newLocation,
        String handler
) implements Command {
}
