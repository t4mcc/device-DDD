package org.dxy.domain.command.scan;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.ScanId;

/**
 * 还盘命令（扫描流程）。
 */
@Builder
public record ReturnDiscCommand(
        ScanId scanId,
        DiscId discId,
        DriveId driveId
) implements Command {
}
