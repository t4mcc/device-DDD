package org.dxy.domain.model.aggregate.process;

import lombok.Getter;
import org.dxy.domain.model.vo.ProcessStatus;
import org.dxy.domain.model.vo.ProcessType;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 回迁（取回）流程聚合。
 */
@Getter
public class Fetch extends ProcessRecord {

    private final DiscId discId;
    private final DriveId driveId;
    private final LogicalDiscId logicalDiscId;

    private Fetch(Long processId, TaskId taskId, DiscId discId, DriveId driveId, LogicalDiscId logicalDiscId) {
        super(processId, taskId);
        this.discId = discId;
        this.driveId = driveId;
        this.logicalDiscId = logicalDiscId;
    }

    public static Fetch create(Long processId, TaskId taskId, DiscId discId, DriveId driveId,
                               LogicalDiscId logicalDiscId) {
        return new Fetch(processId, taskId, discId, driveId, logicalDiscId);
    }

    public static Fetch load(Long processId, TaskId taskId, DiscId discId, DriveId driveId,
                             LogicalDiscId logicalDiscId, ProcessStatus status) {
        Fetch fetch = new Fetch(processId, taskId, discId, driveId, logicalDiscId);
        if (status != null) {
            switch (status) {
                case COMPLETED -> fetch.complete();
                case FAILED -> fetch.fail();
                case CANCELLED -> fetch.cancel();
                case UNKNOWN -> fetch.markUnknown();
                case MANUAL_REQUIRED -> fetch.requireManual();
                default -> {
                }
            }
        }
        return fetch;
    }

    @Override
    public ProcessType getProcessType() {
        return ProcessType.FETCH;
    }
}
