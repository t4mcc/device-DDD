package org.dxy.domain.model.aggregate;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.dxy.domain.event.transport.TransportJobCompletedEvent;
import org.dxy.domain.event.transport.TransportJobCreatedEvent;
import org.dxy.domain.event.transport.TransportJobFailedEvent;
import org.dxy.domain.event.transport.TransportJobStartedEvent;
import org.dxy.domain.model.vo.Location;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.JobId;
import org.dxy.type.constant.JobStatus;
import org.dxy.type.constant.JobType;

@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class TransportJob extends Aggregate {

    private JobId jobId;
    private JobType jobType;
    private JobStatus status;
    private DiscId discId;
    private Location source;
    private Location target;
    private Long correlationId;
    private int retryCount;
    private int maxRetries;
    private String errorCode;
    private String errorMessage;

    public static TransportJob create(JobId jobId, JobType jobType, DiscId discId,
                                       Location source, Location target, Long correlationId, int maxRetries) {
        TransportJob job = TransportJob.builder()
                .jobId(jobId)
                .jobType(jobType)
                .status(JobStatus.CREATED)
                .discId(discId)
                .source(source)
                .target(target)
                .correlationId(correlationId)
                .retryCount(0)
                .maxRetries(maxRetries)
                .build();
        job.addEvent(TransportJobCreatedEvent.builder()
                .jobId(jobId)
                .jobType(jobType)
                .discId(discId)
                .source(source)
                .target(target)
                .correlationId(correlationId)
                .build());
        return job;
    }

    public void start() {
        if (this.status != JobStatus.CREATED && this.status != JobStatus.PENDING) {
            throw new IllegalStateException("Cannot start job at status: " + this.status);
        }
        this.status = JobStatus.EXECUTING;
        addEvent(TransportJobStartedEvent.builder()
                .jobId(jobId)
                .jobType(jobType)
                .discId(discId)
                .source(source)
                .target(target)
                .correlationId(correlationId)
                .build());
    }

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
                .correlationId(correlationId)
                .build());
    }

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
                    .correlationId(correlationId)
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
                    .correlationId(correlationId)
                    .retryable(false)
                    .retryCount(retryCount)
                    .errorCode(errorCode)
                    .errorMessage(errorMessage)
                    .build());
            return false;
        }
    }

    public void cancel() {
        if (this.status == JobStatus.COMPLETED || this.status == JobStatus.CANCELLED) {
            throw new IllegalStateException("Cannot cancel job at status: " + this.status);
        }
        this.status = JobStatus.CANCELLED;
    }
}
