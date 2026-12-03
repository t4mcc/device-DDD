package org.dxy.domain.model.aggregate.process;

import lombok.Getter;
import org.dxy.domain.model.aggregate.Aggregate;
import org.dxy.domain.model.vo.ProcessStatus;
import org.dxy.domain.model.vo.ProcessType;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.FetchId;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 回迁（取回）流程聚合。
 */
@Getter
public class Fetch extends Aggregate {

    private final FetchId fetchId;
    private final TaskId taskId;
    private final DiscId discId;
    private final DriveId driveId;
    private final LogicalDiscId logicalDiscId;
    private ProcessStatus status;

    private Fetch(FetchId fetchId, TaskId taskId, DiscId discId, DriveId driveId, LogicalDiscId logicalDiscId) {
        if (fetchId == null || fetchId.value() == null) {
            throw new IllegalArgumentException("鍥炶縼娴佺▼ID涓嶈兘涓虹┖");
        }
        if (taskId == null) {
            throw new IllegalArgumentException("浠诲姟ID涓嶈兘涓虹┖");
        }
        this.fetchId = fetchId;
        this.taskId = taskId;
        this.discId = discId;
        this.driveId = driveId;
        this.logicalDiscId = logicalDiscId;
        this.status = ProcessStatus.RUNNING;

    }

    public static Fetch create(FetchId fetchId, TaskId taskId, DiscId discId, DriveId driveId,
                               LogicalDiscId logicalDiscId) {
        return new Fetch(fetchId, taskId, discId, driveId, logicalDiscId);

    }

    public static Fetch load(FetchId fetchId, TaskId taskId, DiscId discId, DriveId driveId,
                             LogicalDiscId logicalDiscId, ProcessStatus status) {
        Fetch fetch = new Fetch(fetchId, taskId, discId, driveId, logicalDiscId);
        fetch.applyStatus(status);
        return fetch;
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
        return ProcessType.FETCH;
    }
}
