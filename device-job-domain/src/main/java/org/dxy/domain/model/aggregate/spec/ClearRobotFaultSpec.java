package org.dxy.domain.model.aggregate.spec;

import org.dxy.domain.model.vo.TaskType;

public record ClearRobotFaultSpec() implements TaskSpec {

    @Override
    public TaskType type() {
        return TaskType.CLEAR_ROBOT_FAULT;
    }
}
