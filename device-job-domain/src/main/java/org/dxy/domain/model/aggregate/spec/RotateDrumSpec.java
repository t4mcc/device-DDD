package org.dxy.domain.model.aggregate.spec;

import org.dxy.domain.model.vo.TaskType;

public record RotateDrumSpec(Integer targetColumn) implements TaskSpec {

    public RotateDrumSpec {
        if (targetColumn == null) {
            throw new IllegalArgumentException("转筒旋转必须指定目标列");
        }
    }

    @Override
    public TaskType type() {
        return TaskType.ROTATE_DRUM;
    }
}
