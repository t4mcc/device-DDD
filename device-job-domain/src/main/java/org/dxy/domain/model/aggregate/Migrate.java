package org.dxy.domain.model.aggregate;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.dxy.domain.event.migrate.MigrateFetchedEvent;
import org.dxy.domain.event.migrate.MigrateMovedEvent;
import org.dxy.domain.event.migrate.MigrateResourcesAllocatedEvent;
import org.dxy.domain.event.migrate.MigrateReturnedEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MigrateId;
import org.dxy.domain.model.vo.id.PolicyId;
import org.dxy.type.constant.MigrateStatus;
import org.dxy.type.constant.MigrateStep;

/**
 * 回迁流程聚合根。
 *
 * <p>流程：分配资源（光盘 + 光驱）→ 移盘 → 回迁 → 还盘（可选）。
 * 状态以「完成态」表达当前已完成的步骤：</p>
 *
 * <pre>
 * RESERVED → MOVED → FETCHED → RETURNED
 * </pre>
 */
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Migrate extends Aggregate {

    private MigrateId migrateId;
    private PolicyId policyId;
    private MigrateStep currentStep;
    private MigrateStatus status;
    private DiscId discId;
    private DriveId driveId;
    private String errorCode;
    private String errorReason;

    /**
     * 分配资源：绑定一个可用光盘 + 一个空闲光驱，流程开始。
     */
    public static Migrate allocateResources(MigrateId migrateId, PolicyId policyId, DiscId discId, DriveId driveId) {
        Migrate migrate = Migrate.builder()
                .migrateId(migrateId)
                .policyId(policyId)
                .discId(discId)
                .driveId(driveId)
                .currentStep(MigrateStep.RESERVED)
                .status(MigrateStatus.RUNNING)
                .build();
        migrate.addEvent(MigrateResourcesAllocatedEvent.builder()
                .migrateId(migrateId)
                .discId(discId)
                .driveId(driveId)
                .build());
        return migrate;
    }

    /**
     * 移盘：光盘移入光驱。
     */
    public void move() {
        if (this.currentStep != MigrateStep.RESERVED) {
            throw new IllegalStateException("Cannot move at step: " + this.currentStep);
        }
        this.currentStep = MigrateStep.MOVED;
        this.status = MigrateStatus.RUNNING;
        addEvent(MigrateMovedEvent.builder()
                .migrateId(migrateId)
                .discId(discId)
                .driveId(driveId)
                .build());
    }

    /**
     * 回迁：数据从光盘读取。
     */
    public void fetch() {
        if (this.currentStep != MigrateStep.MOVED) {
            throw new IllegalStateException("Cannot fetch at step: " + this.currentStep);
        }
        this.currentStep = MigrateStep.FETCHED;
        this.status = MigrateStatus.RUNNING;
        addEvent(MigrateFetchedEvent.builder()
                .migrateId(migrateId)
                .discId(discId)
                .driveId(driveId)
                .build());
    }

    /**
     * 还盘：光盘归位，光驱释放。
     */
    public void returnDisc() {
        if (this.currentStep != MigrateStep.FETCHED) {
            throw new IllegalStateException("Cannot return disc at step: " + this.currentStep);
        }
        this.currentStep = MigrateStep.RETURNED;
        this.status = MigrateStatus.SUCCEEDED;
        addEvent(MigrateReturnedEvent.builder()
                .migrateId(migrateId)
                .discId(discId)
                .driveId(driveId)
                .build());
    }

    /**
     * 流程结束（不还盘）。
     */
    public void finish() {
        if (this.currentStep != MigrateStep.FETCHED) {
            throw new IllegalStateException("Cannot finish at step: " + this.currentStep);
        }
        this.currentStep = MigrateStep.RETURNED;
        this.status = MigrateStatus.SUCCEEDED;
    }

    /**
     * 流程失败。
     */
    public void fail(String errorCode, String errorReason) {
        this.status = MigrateStatus.FAILED;
        this.errorCode = errorCode;
        this.errorReason = errorReason;
    }
}
