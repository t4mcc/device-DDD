package org.dxy.domain.event.resource;

import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

/**
 * @ description: 光盘刻录成功完成
 * @ author: dxy
 * @ createTime: 2026/2/8 11:58
 */
public record BurnSucceededEvent(
        Long sagaId,
        DiscId discId,
        DriveId driveId
) {

}
