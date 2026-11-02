package org.dxy.domain.model.aggregate.spec;

import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.TaskType;

public record EjectTraySpec(DriveId driveId) implements TaskSpec {

    public EjectTraySpec {
        if (driveId == null) {
            throw new IllegalArgumentException("弹出抽片必须指定光驱ID");
        }
    }

    @Override
    public TaskType type() {
        return TaskType.EJECT_TRAY;
    }
}
