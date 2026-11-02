package org.dxy.domain.model.aggregate.spec;

import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.TaskType;

public record CloseMagazineSpec(MagazineId magazineId) implements TaskSpec {

    public CloseMagazineSpec {
        if (magazineId == null) {
            throw new IllegalArgumentException("关闭盘匣必须指定盘匣ID");
        }
    }

    @Override
    public TaskType type() {
        return TaskType.CLOSE_MAGAZINE;
    }
}
