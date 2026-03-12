package org.dxy.domain.event.resource;

import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

/**
 * @ description: 光盘刻录失败
 * @ author: dxy
 * @ createTime: 2026/2/8 11:58
 */
public record BurnFailedEvent(
        Long sagaId,
        DiscId discId,
        DriveId driveId,
        String errorMessage
) {

}
