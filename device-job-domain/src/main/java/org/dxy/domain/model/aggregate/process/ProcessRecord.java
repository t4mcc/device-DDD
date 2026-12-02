package org.dxy.domain.model.aggregate.process;

import lombok.Getter;
import org.dxy.domain.model.aggregate.Aggregate;
import org.dxy.domain.model.vo.ProcessStatus;
import org.dxy.domain.model.vo.ProcessType;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 长流程聚合基类：所有业务流程共用 processId/taskId/status。
 */
@Getter
public abstract class ProcessRecord extends Aggregate {

    private final Long processId;
    private final TaskId taskId;
    private ProcessStatus status;

    protected ProcessRecord(Long processId, TaskId taskId) {
        if (processId == null) {
            throw new IllegalArgumentException("流程ID不能为空");
        }
        if (taskId == null) {
            throw new IllegalArgumentException("任务ID不能为空");
        }
        this.processId = processId;
        this.taskId = taskId;
        this.status = ProcessStatus.RUNNING;
    }

    public abstract ProcessType getProcessType();

    public void complete() {
        if (status == ProcessStatus.COMPLETED) {
            return;
        }
        this.status = ProcessStatus.COMPLETED;
    }

    public void fail() {
        if (status == ProcessStatus.FAILED) {
            return;
        }
        this.status = ProcessStatus.FAILED;
    }

    public void cancel() {
        if (status == ProcessStatus.CANCELLED) {
            return;
        }
        this.status = ProcessStatus.CANCELLED;
    }

    public void markUnknown() {
        this.status = ProcessStatus.UNKNOWN;
    }

    public void requireManual() {
        this.status = ProcessStatus.MANUAL_REQUIRED;
    }
}
