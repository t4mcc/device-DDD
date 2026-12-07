package org.dxy.domain.model.aggregate.process;

import lombok.Getter;
import org.dxy.domain.exception.DomainException;
import org.dxy.domain.model.aggregate.Aggregate;
import org.dxy.domain.model.aggregate.process.spec.ProcessSpec;
import org.dxy.domain.model.vo.ProcessStatus;
import org.dxy.domain.model.vo.ProcessType;
import org.dxy.domain.model.vo.id.ProcessId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 通用流程聚合：只承载流程身份、所属任务、业务规格与生命周期状态。
 * <p>业务差异由 {@link ProcessSpec} 表达；聚合本身不承担设备命令发布。</p>
 */
@Getter
public class Process extends Aggregate {

    /** 流程标识 */
    private final ProcessId processId;

    /** 所属任务 */
    private final TaskId taskId;

    /** 业务流程规格 */
    private final ProcessSpec spec;

    /** 流程状态 */
    private ProcessStatus status;

    /** 已记录的执行尝试次数；本次仅透传，不引入自动重试 */
    private int attemptCount;

    private Process(ProcessId processId, TaskId taskId, ProcessSpec spec, ProcessStatus status, int attemptCount) {
        if (processId == null || processId.value() == null) {
            throw new IllegalArgumentException("流程ID不能为空");
        }
        if (taskId == null) {
            throw new IllegalArgumentException("任务ID不能为空");
        }
        if (spec == null) {
            throw new IllegalArgumentException("流程规格不能为空");
        }
        this.processId = processId;
        this.taskId = taskId;
        this.spec = spec;
        this.status = status != null ? status : ProcessStatus.RUNNING;
        this.attemptCount = Math.max(attemptCount, 0);
    }

    /**
     * 创建首次执行的流程。
     *
     * @param processId 流程标识
     * @param taskId    任务标识
     * @param spec      业务流程规格
     * @return 运行中的流程
     */
    public static Process create(ProcessId processId, TaskId taskId, ProcessSpec spec) {
        return new Process(processId, taskId, spec, ProcessStatus.RUNNING, 0);
    }

    /**
     * 从持久化状态还原流程。
     *
     * @param processId    流程标识
     * @param taskId       任务标识
     * @param spec         业务流程规格
     * @param status       流程状态，为空时按运行中处理
     * @param attemptCount 已记录的尝试次数
     * @return 还原后的流程
     */
    public static Process load(ProcessId processId, TaskId taskId, ProcessSpec spec,
                               ProcessStatus status, int attemptCount) {
        return new Process(processId, taskId, spec, status, attemptCount);
    }

    /**
     * 流程类型；由规格派生，避免聚合与规格类型不一致。
     *
     * @return 流程类型
     */
    public ProcessType getProcessType() {
        return spec.type();
    }

    /** 确认流程成功；重复完成保持幂等。 */
    public void complete() {
        if (status == ProcessStatus.COMPLETED) {
            return;
        }
        requireStatus("完成", ProcessStatus.RUNNING);
        this.status = ProcessStatus.COMPLETED;
    }

    /** 登记流程失败；运行中或结果未知时允许登记，重复失败保持幂等。 */
    public void fail() {
        if (status == ProcessStatus.FAILED) {
            return;
        }
        requireStatus("登记失败", ProcessStatus.RUNNING, ProcessStatus.UNKNOWN);
        this.status = ProcessStatus.FAILED;
    }

    /** 取消流程；重复取消保持幂等。 */
    public void cancel() {
        if (status == ProcessStatus.CANCELLED) {
            return;
        }
        requireStatus("取消", ProcessStatus.RUNNING);
        this.status = ProcessStatus.CANCELLED;
    }

    /** 登记结果未知：保留现场，等待后续确认。 */
    public void markUnknown() {
        if (status == ProcessStatus.UNKNOWN) {
            return;
        }
        requireStatus("登记结果未知", ProcessStatus.RUNNING);
        this.status = ProcessStatus.UNKNOWN;
    }

    /** 转人工处理；运行中或结果未知时允许转入。 */
    public void requireManual() {
        if (status == ProcessStatus.MANUAL_REQUIRED) {
            return;
        }
        requireStatus("转人工处理", ProcessStatus.RUNNING, ProcessStatus.UNKNOWN);
        this.status = ProcessStatus.MANUAL_REQUIRED;
    }

    /** 是否为最终态：成功、失败或取消。 */
    public boolean isTerminal() {
        return status == ProcessStatus.COMPLETED
                || status == ProcessStatus.FAILED
                || status == ProcessStatus.CANCELLED;
    }

    /** 是否仍在运行。 */
    public boolean isRunning() {
        return status == ProcessStatus.RUNNING;
    }

    private void requireStatus(String action, ProcessStatus... allowed) {
        for (ProcessStatus candidate : allowed) {
            if (status == candidate) {
                return;
            }
        }
        throw new DomainException("流程 " + processId.value() + " 当前状态为 " + status + "，不能" + action);
    }
}
