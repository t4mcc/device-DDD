package org.dxy.domain.service;

import lombok.Getter;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DriveId;

import java.util.List;

/**
 * 移盘计划：跨聚合前置条件校验通过后的有序步骤序列。
 * <p>只描述“做什么、按什么顺序、失败由谁处理”，不执行任何动作；
 * 执行、硬件调用、持久化与事务都在应用层/基础设施。</p>
 */
@Getter
public final class MovePlan {

    public enum Kind {
        /** 槽位 → 光驱（装盘） */
        LOAD,
        /** 槽位 → 槽位（库内移库） */
        MOVE,
        /** 光驱 → 槽位（归还） */
        RETURN
    }

    private final Kind kind;
    /** 源槽位（LOAD/MOVE）；RETURN 为 null */
    private final DiscPosition sourceLocation;
    /** 目标槽位（MOVE/RETURN）；LOAD 为 null */
    private final DiscPosition targetLocation;
    /** 源光驱（RETURN）；其余为 null */
    private final DriveId sourceDriveId;
    /** 目标光驱（LOAD）；其余为 null */
    private final DriveId targetDriveId;
    private final List<MoveStep> steps;
    private int cursor;

    private MovePlan(Kind kind, DiscPosition sourceLocation, DiscPosition targetLocation,
                     DriveId sourceDriveId, DriveId targetDriveId, List<MoveStep> steps) {
        this.kind = kind;
        this.sourceLocation = sourceLocation;
        this.targetLocation = targetLocation;
        this.sourceDriveId = sourceDriveId;
        this.targetDriveId = targetDriveId;
        this.steps = List.copyOf(steps);
    }

    public static MovePlan of(Kind kind, DiscPosition sourceLocation, DiscPosition targetLocation,
                              DriveId sourceDriveId, DriveId targetDriveId, List<MoveStep> steps) {
        return new MovePlan(kind, sourceLocation, targetLocation, sourceDriveId, targetDriveId, steps);
    }

    /** 当前应执行的步骤；计划已走完时返回 {@code null}。 */
    public MoveStep current() {
        return cursor < steps.size() ? steps.get(cursor) : null;
    }

    /** 推进一步（由应用层在动作完成后调用）。 */
    public void advance() {
        if (cursor < steps.size()) {
            cursor++;
        }
    }

    public boolean isDone() {
        return cursor >= steps.size();
    }
}
