package org.dxy.domain.model.aggregate;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.dxy.domain.event.scan.ScanMovedEvent;
import org.dxy.domain.event.scan.ScanResourcesAllocatedEvent;
import org.dxy.domain.event.scan.ScanReturnedEvent;
import org.dxy.domain.event.scan.ScanScannedEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.ScanId;
import org.dxy.type.constant.ScanStatus;
import org.dxy.type.constant.ScanStep;

/**
 * 扫描流程聚合根。
 *
 * <p>流程：分配资源（光盘 + 光驱）→ 移盘 → 扫描 → 还盘。
 * 状态以「完成态」表达当前已完成的步骤：</p>
 *
 * <pre>
 * RESERVED → MOVED → SCANNED → RETURNED
 * </pre>
 */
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

    /**
     * 分配资源：绑定一个可用光盘 + 一个空闲光驱，流程开始。
     */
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

    /**
     * 移盘：光盘移入光驱。
     */
    public void move() {
        if (this.currentStep != ScanStep.RESERVED) {
            throw new IllegalStateException("Cannot move at step: " + this.currentStep);
        }
        this.currentStep = ScanStep.MOVED;
        this.status = ScanStatus.RUNNING;
        addEvent(ScanMovedEvent.builder()
                .scanId(scanId)
                .discId(discId)
                .driveId(driveId)
                .build());
    }

    /**
     * 扫描：读取光盘数据。
     */
    public void scan() {
        if (this.currentStep != ScanStep.MOVED) {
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

    /**
     * 还盘：光盘归位，光驱释放。
     */
    public void returnDisc() {
        if (this.currentStep != ScanStep.SCANNED) {
            throw new IllegalStateException("Cannot return disc at step: " + this.currentStep);
        }
        this.currentStep = ScanStep.RETURNED;
        this.status = ScanStatus.SUCCEEDED;
        addEvent(ScanReturnedEvent.builder()
                .scanId(scanId)
                .discId(discId)
                .driveId(driveId)
                .build());
    }

    /**
     * 流程失败。
     */
    public void fail(String errorCode, String errorReason) {
        this.status = ScanStatus.FAILED;
        this.errorCode = errorCode;
        this.errorReason = errorReason;
    }
}
