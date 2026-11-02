package org.dxy.domain.model.aggregate.spec;

import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.TaskType;

public record PickDiscSpec(DiscId discId) implements TaskSpec {

    public PickDiscSpec {
        if (discId == null) {
            throw new IllegalArgumentException("取盘必须指定光盘ID");
        }
    }

    @Override
    public TaskType type() {
        return TaskType.PICK_DISC;
    }
}
