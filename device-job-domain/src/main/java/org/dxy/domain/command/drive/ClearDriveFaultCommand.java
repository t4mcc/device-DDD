package org.dxy.domain.command.drive;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DriveId;

/** 命令：清除光驱故障（FAULT → IDLE） */
@Builder
public record ClearDriveFaultCommand(
        DriveId driveId
) implements Command {
}
