package org.dxy.domain.model.aggregate.spec;

import org.dxy.type.constant.TaskType;

public record HomeRobotArmSpec() implements TaskSpec {

    @Override
    public TaskType type() {
        return TaskType.HOME_ROBOT_ARM;
    }
}
