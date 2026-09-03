package org.dxy.domain.model.aggregate;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.dxy.domain.event.scan.ScanResourcesAllocatedEvent;
import org.dxy.domain.event.scan.ScanScannedEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.ScanId;
import org.dxy.type.constant.ScanStatus;
import org.dxy.type.constant.ScanStep;

@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Scan extends Aggregate {

    private ScanId scanId;
    private ScanStep currentStep;
    private ScanStatus status;
    private DiscId discId;
    private DriveId driveId;
    private String errorCode;
    private String errorReason;

    public static Scan allocateResources(ScanId scanId, DiscId discId, DriveId driveId) {
        Scan scan = Scan.builder()
                .scanId(scanId)
                .discId(discId)
                .driveId(driveId)
                .currentStep(ScanStep.RESERVED)
                .status(ScanStatus.RUNNING)
                .build();
        scan.addEvent(ScanResourcesAllocatedEvent.builder()
                .scanId(scanId)
                .discId(discId)
                .driveId(driveId)
                .build());
        return scan;
    }

    public void scan() {
        if (this.currentStep != ScanStep.RESERVED) {
            throw new IllegalStateException("Cannot scan at step: " + this.currentStep);
        }
        this.currentStep = ScanStep.SCANNED;
        this.status = ScanStatus.RUNNING;
        addEvent(ScanScannedEvent.builder()
                .scanId(scanId)
                .discId(discId)
                .driveId(driveId)
                .build());
    }

    public void fail(String errorCode, String errorReason) {
        this.status = ScanStatus.FAILED;
        this.errorCode = errorCode;
        this.errorReason = errorReason;
    }
}
