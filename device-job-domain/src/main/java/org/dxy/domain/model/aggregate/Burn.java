package org.dxy.domain.model.aggregate;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.dxy.domain.event.burn.BurnBurnedEvent;
import org.dxy.domain.event.burn.BurnResourcesAllocatedEvent;
import org.dxy.domain.model.vo.id.BurnId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.constant.BurnStatus;
import org.dxy.type.constant.BurnStep;

@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Burn extends Aggregate {

    private BurnId burnId;
    private BurnStep currentStep;
    private BurnStatus status;
    private DiscId discId;
    private DriveId driveId;
    private String errorCode;
    private String errorReason;

    public static Burn allocateResources(BurnId burnId, DiscId discId, DriveId driveId) {
        Burn burn = Burn.builder()
                .burnId(burnId)
                .discId(discId)
                .driveId(driveId)
                .currentStep(BurnStep.RESERVED)
                .status(BurnStatus.RUNNING)
                .build();
        burn.addEvent(BurnResourcesAllocatedEvent.builder()
                .burnId(burnId)
                .discId(discId)
                .driveId(driveId)
                .build());
        return burn;
    }

    public void burn() {
        if (this.currentStep != BurnStep.RESERVED) {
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

    public void fail(String errorCode, String errorReason) {
        this.status = BurnStatus.FAILED;
        this.errorCode = errorCode;
        this.errorReason = errorReason;
    }
}
