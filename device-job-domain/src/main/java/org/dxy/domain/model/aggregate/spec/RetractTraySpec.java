package org.dxy.domain.model.aggregate.spec;

import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.TaskType;

public record RetractTraySpec(DriveId driveId) implements TaskSpec {

    public RetractTraySpec {
        if (driveId == null) {
            throw new IllegalArgumentException("收回抽片必须指定光驱ID");
        }
    }

    @Override
    public TaskType type() {
        return TaskType.RETRACT_TRAY;
    }
}
