package org.dxy.domain.model.aggregate.spec;

import org.dxy.type.constant.TaskType;

public record HomeDrumSpec() implements TaskSpec {

    @Override
    public TaskType type() {
        return TaskType.HOME_DRUM;
    }
}
