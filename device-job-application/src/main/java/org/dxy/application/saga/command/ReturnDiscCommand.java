package org.dxy.application.saga.command;

import lombok.Builder;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

/**
 * @ description: 还盘命令
 * @ author: dxy
 * @ createTime: 2026/2/27 
 */
@Builder
public record ReturnDiscCommand(
        Long sagaId,
        DiscId discId,
        DriveId driveId
) {
}