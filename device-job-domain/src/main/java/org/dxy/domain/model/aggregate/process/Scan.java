package org.dxy.domain.model.aggregate.process;

import lombok.Getter;
import org.dxy.domain.model.vo.ProcessStatus;
import org.dxy.domain.model.vo.ProcessType;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 扫描流程聚合。
 */
@Getter
public class Scan extends ProcessRecord {

    private final DiscId discId;
    private final DriveId driveId;

    private Scan(Long processId, TaskId taskId, DiscId discId, DriveId driveId) {
        super(processId, taskId);
        this.discId = discId;
        this.driveId = driveId;
    }

    public static Scan create(Long processId, TaskId taskId, DiscId discId, DriveId driveId) {
        return new Scan(processId, taskId, discId, driveId);
    }

    public static Scan load(Long processId, TaskId taskId, DiscId discId, DriveId driveId, ProcessStatus status) {
        Scan scan = new Scan(processId, taskId, discId, driveId);
        applyStatus(scan, status);
        return scan;
    }

    private static void applyStatus(ProcessRecord process, ProcessStatus status) {
        if (status == null) {
            return;
        }
        switch (status) {
            case COMPLETED -> process.complete();
            case FAILED -> process.fail();
            case CANCELLED -> process.cancel();
            case UNKNOWN -> process.markUnknown();
            case MANUAL_REQUIRED -> process.requireManual();
            default -> {
            }
        }
    }

    @Override
    public ProcessType getProcessType() {
        return ProcessType.SCAN;
    }
}
