package org.dxy.domain.model.aggregate.spec;

import org.dxy.domain.model.vo.TaskType;

public record HomeRobotArmSpec() implements TaskSpec {

    @Override
    public TaskType type() {
        return TaskType.HOME_ROBOT_ARM;
    }
}
