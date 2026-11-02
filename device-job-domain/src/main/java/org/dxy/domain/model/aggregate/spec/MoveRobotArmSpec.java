package org.dxy.domain.model.aggregate.spec;

import org.dxy.domain.model.vo.TaskType;

public record MoveRobotArmSpec(Integer targetLayer, Integer targetSlot) implements TaskSpec {

    public MoveRobotArmSpec {
        if (targetLayer == null || targetSlot == null) {
            throw new IllegalArgumentException("机械手移动必须指定目标层和槽位");
        }
    }

    @Override
    public TaskType type() {
        return TaskType.MOVE_ROBOT_ARM;
    }
}
