package org.dxy.domain.model.aggregate.spec;

import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.TaskType;

public record ClearDriveFaultSpec(DriveId driveId) implements TaskSpec {

    public ClearDriveFaultSpec {
        if (driveId == null) {
            throw new IllegalArgumentException("清除光驱故障必须指定光驱ID");
        }
    }

    @Override
    public TaskType type() {
        return TaskType.CLEAR_DRIVE_FAULT;
    }
}
