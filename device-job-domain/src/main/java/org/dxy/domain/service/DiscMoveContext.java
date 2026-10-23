package org.dxy.domain.service;

import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.TaskId;

/** 一次移盘所需的聚合上下文。 */
public record DiscMoveContext(
        TaskId taskId,
        Device device,
        Magazine sourceMagazine,
        Magazine targetMagazine,
        Drive drive,
        Disc disc,
        DiscPosition sourcePosition,
        DiscPosition targetPosition
) {
}
