package org.dxy.domain.event.resource;

import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

/**
 * @ description: 光盘已从盘位移入光驱
 * @ author: dxy
 * @ createTime: 2026/2/8 11:53
 */
public record DiscMovedEvent(
        DiscId discId,
        DriveId driveId
) {

}
