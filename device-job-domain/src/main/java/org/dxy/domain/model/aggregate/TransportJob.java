package org.dxy.domain.model.aggregate;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.dxy.domain.event.transport.TransportJobCompletedEvent;
import org.dxy.domain.event.transport.TransportJobCreatedEvent;
import org.dxy.domain.event.transport.TransportJobEjectEvent;
import org.dxy.domain.event.transport.TransportJobFailedEvent;
import org.dxy.domain.event.transport.TransportJobMoveToDriveEvent;
import org.dxy.domain.event.transport.TransportJobReturnToSlotEvent;
import org.dxy.domain.model.vo.Location;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.JobId;
import org.dxy.type.constant.JobStatus;

/**
 * 运输任务聚合根（TransportJob）。
 *
 * <p>建模物理机器人移动光盘的操作，支持三种业务意图：</p>
 * <ul>
 *   <li>{@code moveToDrive} — 光盘从料槽移动到光驱</li>
 *   <li>{@code returnToOriginalSlot} — 光盘从光驱归还到原料槽</li>
 *   <li>{@code eject} — 光盘弹出到托盘</li>
 * </ul>
 *
 * <p>状态机：</p>
 * <pre>
 * CREATED → {moveToDrive / returnToOriginalSlot / eject} → EXECUTING → COMPLETED
 *                                                                 ↘ FAILED → (retry) → EXECUTING
 *                                                                 ↘ CANCELLED
 * </pre>
 *
 * <p>业务意图由领域方法表达，物理执行反馈由 complete / fail 接收。</p>
 */
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class TransportJob extends Aggregate {

    private JobId jobId;
    private String jobType;
    private JobStatus status;
    private DiscId discId;
    private Location source;
    private Location target;
    private int retryCount;
    private int maxRetries;
    private String errorCode;
    private String errorMessage;

    /**
     * 创建运输任务（工厂方法）。
     */
    public static TransportJob create(JobId jobId, String jobType, DiscId discId,
                                       Location source, int maxRetries) {
        TransportJob job = TransportJob.builder()
                .jobId(jobId)
                .jobType(jobType)
                .status(JobStatus.CREATED)
                .discId(discId)
                .source(source)
                .target(source)
                .retryCount(0)
                .maxRetries(maxRetries)
                .build();
        job.addEvent(TransportJobCreatedEvent.builder()
                .jobId(jobId)
                .jobType(jobType)
                .discId(discId)
                .source(source)
                .build());
        return job;
    }

    /**
     * 业务意图：搬盘到光驱。
     * <p>source 必须是 SLOT，target 设为目标 DRIVE。</p>
     */
    public void moveToDrive(DriveId driveId) {
        if (this.status != JobStatus.CREATED && this.status != JobStatus.PENDING) {
            throw new IllegalStateException("Cannot moveToDrive at status: " + this.status);
        }
        this.target = Location.drive(driveId.value());
        this.status = JobStatus.EXECUTING;
        addEvent(TransportJobMoveToDriveEvent.builder()
                .jobId(jobId)
                .jobType(jobType)
                .discId(discId)
                .source(source)
                .target(target)
                .driveId(driveId)
                .build());
    }

    /**
     * 业务意图：归还原槽位。
     * <p>当前光盘必须在 DRIVE，归还到 source（原槽位）。</p>
     */
    public void returnToOriginalSlot() {
        if (this.status != JobStatus.CREATED && this.status != JobStatus.PENDING) {
            throw new IllegalStateException("Cannot returnToOriginalSlot at status: " + this.status);
        }
        this.target = this.source;
        this.status = JobStatus.EXECUTING;
        addEvent(TransportJobReturnToSlotEvent.builder()
                .jobId(jobId)
                .jobType(jobType)
                .discId(discId)
                .source(source)
                .target(target)
                .build());
    }

    /**
     * 业务意图：弹出光盘。
     * <p>当前必须有盘，弹出到托盘。</p>
     */
    public void eject(Location ejectTray) {
        if (this.status != JobStatus.CREATED && this.status != JobStatus.PENDING) {
            throw new IllegalStateException("Cannot eject at status: " + this.status);
        }
        this.target = ejectTray;
        this.status = JobStatus.EXECUTING;
        addEvent(TransportJobEjectEvent.builder()
                .jobId(jobId)
                .jobType(jobType)
                .discId(discId)
                .source(source)
                .target(target)
                .build());
    }

    /**
     * 物理执行完成（外部回调）。
     */
    public void complete() {
        if (this.status != JobStatus.EXECUTING) {
            throw new IllegalStateException("Cannot complete job at status: " + this.status);
        }
        this.status = JobStatus.COMPLETED;
        addEvent(TransportJobCompletedEvent.builder()
                .jobId(jobId)
                .jobType(jobType)
                .discId(discId)
                .source(source)
                .target(target)
                .build());
    }

    /**
     * 物理执行失败（外部回调），判断是否可重试。
     *
     * @return true 如果还可以重试，false 如果已达最大重试次数
     */
    public boolean fail(String errorCode, String errorMessage) {
        if (this.status != JobStatus.EXECUTING) {
            throw new IllegalStateException("Cannot fail job at status: " + this.status);
        }
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
        this.retryCount++;

        if (this.retryCount < this.maxRetries) {
            this.status = JobStatus.PENDING;
            addEvent(TransportJobFailedEvent.builder()
                    .jobId(jobId)
                    .jobType(jobType)
                    .discId(discId)
                    .source(source)
                    .target(target)
                    .retryable(true)
                    .retryCount(retryCount)
                    .errorCode(errorCode)
                    .errorMessage(errorMessage)
                    .build());
            return true;
        } else {
            this.status = JobStatus.FAILED;
            addEvent(TransportJobFailedEvent.builder()
                    .jobId(jobId)
                    .jobType(jobType)
                    .discId(discId)
                    .source(source)
                    .target(target)
                    .retryable(false)
                    .retryCount(retryCount)
                    .errorCode(errorCode)
                    .errorMessage(errorMessage)
                    .build());
            return false;
        }
    }

    /**
     * 取消运输任务。
     */
    public void cancel() {
        if (this.status == JobStatus.COMPLETED || this.status == JobStatus.CANCELLED) {
            throw new IllegalStateException("Cannot cancel job at status: " + this.status);
        }
        this.status = JobStatus.CANCELLED;
    }
}
