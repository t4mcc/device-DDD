package org.dxy.domain.model.aggregate.process;

import lombok.Getter;
import org.dxy.domain.model.vo.ProcessType;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 刻录流程聚合。
 */
@Getter
public class Burn extends ProcessRecord {

    private final DiscId discId;
    private final DriveId driveId;
    private final LogicalDiscId logicalDiscId;

    private Burn(Long processId, TaskId taskId, DiscId discId, DriveId driveId, LogicalDiscId logicalDiscId) {
        super(processId, taskId);
        this.discId = discId;
        this.driveId = driveId;
        this.logicalDiscId = logicalDiscId;
    }

    public static Burn create(Long processId, TaskId taskId, DiscId discId, DriveId driveId,
                              LogicalDiscId logicalDiscId) {
        return new Burn(processId, taskId, discId, driveId, logicalDiscId);
    }

    public static Burn load(Long processId, TaskId taskId, DiscId discId, DriveId driveId,
                            LogicalDiscId logicalDiscId,
                            org.dxy.domain.model.vo.ProcessStatus status) {
        Burn burn = new Burn(processId, taskId, discId, driveId, logicalDiscId);
        if (status != null) {
            switch (status) {
                case COMPLETED -> burn.complete();
                case FAILED -> burn.fail();
                case CANCELLED -> burn.cancel();
                case UNKNOWN -> burn.markUnknown();
                case MANUAL_REQUIRED -> burn.requireManual();
                default -> {
                }
            }
        }
        return burn;
    }

    @Override
    public ProcessType getProcessType() {
        return ProcessType.BURN;
    }
}
