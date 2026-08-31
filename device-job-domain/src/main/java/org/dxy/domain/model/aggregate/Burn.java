package org.dxy.domain.model.aggregate;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.dxy.domain.event.burn.BurnBurnedEvent;
import org.dxy.domain.event.burn.BurnMovedEvent;
import org.dxy.domain.event.burn.BurnResourcesAllocatedEvent;
import org.dxy.domain.event.burn.BurnReturnedEvent;
import org.dxy.domain.model.vo.id.BurnId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.constant.BurnStatus;
import org.dxy.type.constant.BurnStep;

/**
 * 烧录流程聚合根。
 *
 * <p>四步流程：分配资源（光盘 + 光驱）→ 移盘 → 刻录 → 还盘。
 * 状态以「完成态」表达当前已完成的步骤：</p>
 *
 * <pre>
 * RESERVED → MOVED → BURNED → RETURNED
 * </pre>
 */
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)   // 私有构造器
public class Burn extends Aggregate {

    private BurnId burnId;
    private BurnStep currentStep;
    private BurnStatus status;
    private DiscId discId;
    private DriveId driveId;
    private String errorCode;
    private String errorReason;

    /**
     * 分配资源：绑定一个可用光盘 + 一个空闲光驱，流程开始。
     */
    public static Burn allocateResources(BurnId burnId, DiscId discId, DriveId driveId) {
        Burn burn = Burn.builder()
                .burnId(burnId)
                .discId(discId)
                .driveId(driveId)
                .currentStep(BurnStep.RESERVED)
                .status(BurnStatus.SUCCEEDED)
                .build();
        burn.addEvent(BurnResourcesAllocatedEvent.builder()
                .burnId(burnId)
                .discId(discId)
                .driveId(driveId)
                .build());
        return burn;
    }

    /**
     * 移盘：光盘移入光驱。
     */
    public void move() {
        if (this.currentStep != BurnStep.RESERVED) {
            throw new IllegalStateException("Cannot move at step: " + this.currentStep);
        }
        this.currentStep = BurnStep.MOVED;
        this.status = BurnStatus.SUCCEEDED;
        addEvent(BurnMovedEvent.builder()
                .burnId(burnId)
                .discId(discId)
                .driveId(driveId)
                .build());
    }

    /**
     * 刻录：数据写入光盘。
     */
    public void burn() {
        if (this.currentStep != BurnStep.MOVED) {
            throw new IllegalStateException("Cannot burn at step: " + this.currentStep);
        }
        this.currentStep = BurnStep.BURNED;
        this.status = BurnStatus.SUCCEEDED;
        addEvent(BurnBurnedEvent.builder()
                .burnId(burnId)
                .discId(discId)
                .driveId(driveId)
                .build());
    }

    /**
     * 还盘：光盘归位，光驱释放，流程结束。
     */
    public void returnDisc() {
        if (this.currentStep != BurnStep.BURNED) {
            throw new IllegalStateException("Cannot return disc at step: " + this.currentStep);
        }
        this.currentStep = BurnStep.RETURNED;
        this.status = BurnStatus.SUCCEEDED;
        addEvent(BurnReturnedEvent.builder()
                .burnId(burnId)
                .discId(discId)
                .driveId(driveId)
                .build());
    }

    /**
     * 流程失败。
     */
    public void fail(String errorCode, String errorReason) {
        this.status = BurnStatus.FAILED;
        this.errorCode = errorCode;
        this.errorReason = errorReason;
    }
}
