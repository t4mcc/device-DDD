package org.dxy.domain.model.aggregate.spec;

import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.TaskType;

public record BurnSpec(DiscId discId, DriveId driveId) implements DiscDriveSpec {

    public BurnSpec {
        if (discId == null || driveId == null) {
            throw new IllegalArgumentException("刻录任务必须指定光盘ID和目标光驱ID");
        }
    }

    @Override
    public TaskType type() {
        return TaskType.BURN;
    }

    @Override
    public BurnSpec assign(DiscId discId, DriveId driveId) {
        return new BurnSpec(discId != null ? discId : this.discId,
                driveId != null ? driveId : this.driveId);
    }
}
