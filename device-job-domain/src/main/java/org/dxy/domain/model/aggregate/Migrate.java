package org.dxy.domain.model.aggregate;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.dxy.domain.event.migrate.MigrateFetchedEvent;
import org.dxy.domain.event.migrate.MigrateResourcesAllocatedEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MigrateId;
import org.dxy.domain.model.vo.id.PolicyId;
import org.dxy.type.constant.MigrateStatus;
import org.dxy.type.constant.MigrateStep;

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

    public void fetch() {
        if (this.currentStep != MigrateStep.RESERVED) {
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

    public void finish() {
        if (this.currentStep != MigrateStep.FETCHED) {
            throw new IllegalStateException("Cannot finish at step: " + this.currentStep);
        }
        this.currentStep = MigrateStep.FETCHED;
        this.status = MigrateStatus.SUCCEEDED;
    }

    public void fail(String errorCode, String errorReason) {
        this.status = MigrateStatus.FAILED;
        this.errorCode = errorCode;
        this.errorReason = errorReason;
    }
}
