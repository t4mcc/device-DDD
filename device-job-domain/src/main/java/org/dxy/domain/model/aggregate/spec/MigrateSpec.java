package org.dxy.domain.model.aggregate.spec;

import org.dxy.domain.model.vo.MigrateReturnMode;
import org.dxy.domain.model.vo.TaskType;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.LogicalDiscId;

public record MigrateSpec(DiscId discId, DriveId driveId, LogicalDiscId logicalDiscId,
                          MigrateReturnMode returnMode) implements DiscDriveSpec {

    public MigrateSpec(DiscId discId, DriveId driveId) {
        this(discId, driveId, null, MigrateReturnMode.RETURN_DISC);
    }

    public MigrateSpec(DiscId discId, DriveId driveId, LogicalDiscId logicalDiscId) {
        this(discId, driveId, logicalDiscId, MigrateReturnMode.RETURN_DISC);
    }

    public MigrateSpec {
        if (discId == null || driveId == null) {
            throw new IllegalArgumentException("回迁任务必须指定光盘ID和目标光驱ID");
        }
        if (returnMode == null) {
            returnMode = MigrateReturnMode.RETURN_DISC;
        }
    }

    @Override
    public TaskType type() {
        return TaskType.MIGRATE;
    }

    @Override
    public MigrateSpec assign(DiscId discId, DriveId driveId) {
        return new MigrateSpec(discId != null ? discId : this.discId,
                driveId != null ? driveId : this.driveId,
                this.logicalDiscId,
                this.returnMode);
    }
}
