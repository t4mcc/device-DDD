package org.dxy.domain.command.scan;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.ScanId;

/**
 * 扫描命令（读取光盘数据）。
 */
@Builder
public record ScanDiscCommand(
        ScanId scanId,
        DiscId discId,
        DriveId driveId
) implements Command {
}
