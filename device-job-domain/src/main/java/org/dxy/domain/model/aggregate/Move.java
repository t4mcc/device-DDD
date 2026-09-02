package org.dxy.domain.model.aggregate;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.dxy.domain.event.move.MoveMovedEvent;
import org.dxy.domain.event.move.MoveResourcesAllocatedEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MoveId;
import org.dxy.type.constant.MoveStatus;
import org.dxy.type.constant.MoveStep;

/**
 * 移动操作聚合根。
 *
 * <p>单步操作：分配资源（光盘 + 光驱）→ 移盘 → 完成。</p>
 *
 * <pre>
 * RESERVED → MOVED
 * </pre>
 */
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Move extends Aggregate {

    private MoveId moveId;
    private MoveStep currentStep;
    private MoveStatus status;
    private DiscId discId;
    private DriveId driveId;
    private String errorCode;
    private String errorReason;

    /**
     * 分配资源：绑定一个可用光盘 + 一个空闲光驱，操作开始。
     */
    public static Move allocateResources(MoveId moveId, DiscId discId, DriveId driveId) {
        Move move = Move.builder()
                .moveId(moveId)
                .discId(discId)
                .driveId(driveId)
                .currentStep(MoveStep.RESERVED)
                .status(MoveStatus.RUNNING)
                .build();
        move.addEvent(MoveResourcesAllocatedEvent.builder()
                .moveId(moveId)
                .discId(discId)
                .driveId(driveId)
                .build());
        return move;
    }

    /**
     * 移盘：光盘移入光驱。
     */
    public void move() {
        if (this.currentStep != MoveStep.RESERVED) {
            throw new IllegalStateException("Cannot move at step: " + this.currentStep);
        }
        this.currentStep = MoveStep.MOVED;
        this.status = MoveStatus.SUCCEEDED;
        addEvent(MoveMovedEvent.builder()
                .moveId(moveId)
                .discId(discId)
                .driveId(driveId)
                .build());
    }

    /**
     * 操作失败。
     */
    public void fail(String errorCode, String errorReason) {
        this.status = MoveStatus.FAILED;
        this.errorCode = errorCode;
        this.errorReason = errorReason;
    }
}
