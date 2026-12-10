package org.dxy.domain.model.aggregate.spec;

import org.dxy.domain.model.vo.TaskType;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

/**
 * 移盘任务规格：光盘 + 显式目标位置。
 * <p>源位置不进入规格，执行时由光盘当前位置推导。</p>
 */
public record MoveSpec(DiscId discId, MoveTarget target) implements TaskSpec {

    public MoveSpec {
        if (discId == null || discId.value() == null) {
            throw new IllegalArgumentException("移盘任务必须指定光盘ID");
        }
        if (target == null) {
            throw new IllegalArgumentException("移盘任务必须指定目标位置");
        }
    }

    /**
     * 兼容旧构造：目标为光驱。
     *
     * @param discId  光盘标识
     * @param driveId 目标光驱标识
     */
    public MoveSpec(DiscId discId, DriveId driveId) {
        this(discId, driveId == null ? null : new MoveTarget.ToDrive(driveId));
    }

    @Override
    public TaskType type() {
        return TaskType.MOVE;
    }
}
