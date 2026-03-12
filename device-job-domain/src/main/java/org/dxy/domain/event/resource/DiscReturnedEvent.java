package org.dxy.domain.event.resource;

import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

/**
 * @ description: 光盘已归还至盘位
 * @ author: dxy
 * @ createTime: 2026/2/8 11:57
 */
public record DiscReturnedEvent(
        Long sagaId,
        DiscId discId,
        DriveId driveId
) {

}
