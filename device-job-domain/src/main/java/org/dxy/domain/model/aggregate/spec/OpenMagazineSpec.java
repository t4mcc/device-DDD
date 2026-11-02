package org.dxy.domain.model.aggregate.spec;

import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.TaskType;

public record OpenMagazineSpec(MagazineId magazineId) implements TaskSpec {

    public OpenMagazineSpec {
        if (magazineId == null) {
            throw new IllegalArgumentException("拉开盘匣必须指定盘匣ID");
        }
    }

    @Override
    public TaskType type() {
        return TaskType.OPEN_MAGAZINE;
    }
}
