package org.dxy.domain.model.aggregate.process;

import lombok.Getter;
import org.dxy.domain.model.aggregate.Aggregate;
import org.dxy.domain.model.vo.ProcessStatus;
import org.dxy.domain.model.vo.ProcessType;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.ScanId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 扫描流程聚合。
 */
@Getter
public class Scan extends Aggregate {

    private final ScanId scanId;
    private final TaskId taskId;
    private final DiscId discId;
    private final DriveId driveId;
    private ProcessStatus status;

    private Scan(ScanId scanId, TaskId taskId, DiscId discId, DriveId driveId) {
        if (scanId == null || scanId.value() == null) {
            throw new IllegalArgumentException("鎵弿娴佺▼ID涓嶈兘涓虹┖");
        }
        if (taskId == null) {
            throw new IllegalArgumentException("浠诲姟ID涓嶈兘涓虹┖");
        }
        this.scanId = scanId;
        this.taskId = taskId;
        this.discId = discId;
        this.driveId = driveId;
        this.status = ProcessStatus.RUNNING;
    }

    public static Scan create(ScanId scanId, TaskId taskId, DiscId discId, DriveId driveId) {
        return new Scan(scanId, taskId, discId, driveId);
    }

    public static Scan load(ScanId scanId, TaskId taskId, DiscId discId, DriveId driveId, ProcessStatus status) {
        Scan scan = new Scan(scanId, taskId, discId, driveId);
        scan.applyStatus(status);
        return scan;
    }

    public void complete() {
        status = ProcessStatus.COMPLETED;
    }

    public void fail() {
        status = ProcessStatus.FAILED;
    }

    public void cancel() {
        status = ProcessStatus.CANCELLED;
    }

    public void markUnknown() {
        status = ProcessStatus.UNKNOWN;
    }

    public void requireManual() {
        status = ProcessStatus.MANUAL_REQUIRED;
    }

    private void applyStatus(ProcessStatus value) {
        if (value == null) {
            return;
        }
        switch (value) {
            case COMPLETED -> complete();
            case FAILED -> fail();
            case CANCELLED -> cancel();
            case UNKNOWN -> markUnknown();
            case MANUAL_REQUIRED -> requireManual();
            default -> {
            }
        }
    }

    public ProcessType getProcessType() {
        return ProcessType.SCAN;
    }
}
