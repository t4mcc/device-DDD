package org.dxy.domain.model.aggregate.spec;

import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.TaskType;

public record PlaceDiscSpec(DiscId discId, DriveId driveId, DiscPosition targetLocation) implements TaskSpec {

    public PlaceDiscSpec {
        if (discId == null) {
            throw new IllegalArgumentException("放盘必须指定光盘ID");
        }
        if (driveId == null && targetLocation == null) {
            throw new IllegalArgumentException("放盘必须指定光驱ID或目标槽位");
        }
    }

    @Override
    public TaskType type() {
        return TaskType.PLACE_DISC;
    }
}
