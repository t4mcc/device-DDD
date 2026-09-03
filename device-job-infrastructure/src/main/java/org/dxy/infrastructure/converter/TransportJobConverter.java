package org.dxy.infrastructure.converter;

import org.dxy.domain.model.aggregate.TransportJob;
import org.dxy.domain.model.vo.Location;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.JobId;
import org.dxy.type.constant.JobStatus;
import org.dxy.type.constant.JobType;
import org.dxy.type.constant.LocationType;
import org.dxy.type.po.TransportJobPO;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface TransportJobConverter {

    default TransportJobPO toPO(TransportJob job) {
        if (job == null) return null;
        return TransportJobPO.builder()
                .id(job.getJobId() != null ? job.getJobId().value() : null)
                .jobType(job.getJobType() != null ? job.getJobType().name() : null)
                .status(job.getStatus() != null ? job.getStatus().name() : null)
                .discId(job.getDiscId() != null ? job.getDiscId().value() : null)
                .sourceType(job.getSource() != null ? job.getSource().getType().name() : null)
                .sourceResourceId(job.getSource() != null ? job.getSource().getResourceId() : null)
                .targetType(job.getTarget() != null ? job.getTarget().getType().name() : null)
                .targetResourceId(job.getTarget() != null ? job.getTarget().getResourceId() : null)
                .correlationId(job.getCorrelationId())
                .retryCount(job.getRetryCount())
                .maxRetries(job.getMaxRetries())
                .errorCode(job.getErrorCode())
                .errorMessage(job.getErrorMessage())
                .build();
    }

    default TransportJob toDomain(TransportJobPO po) {
        if (po == null) return null;
        Location source = null;
        if (po.getSourceType() != null) {
            source = new Location(LocationType.valueOf(po.getSourceType()), po.getSourceResourceId());
        }
        Location target = null;
        if (po.getTargetType() != null && po.getTargetResourceId() != null) {
            target = new Location(LocationType.valueOf(po.getTargetType()), po.getTargetResourceId());
        }
        return TransportJob.builder()
                .jobId(po.getId() != null ? JobId.of(po.getId()) : null)
                .jobType(po.getJobType() != null ? JobType.valueOf(po.getJobType()) : null)
                .status(po.getStatus() != null ? JobStatus.valueOf(po.getStatus()) : null)
                .discId(po.getDiscId() != null ? DiscId.of(po.getDiscId()) : null)
                .source(source)
                .target(target)
                .correlationId(po.getCorrelationId())
                .retryCount(po.getRetryCount() != null ? po.getRetryCount() : 0)
                .maxRetries(po.getMaxRetries() != null ? po.getMaxRetries() : 3)
                .errorCode(po.getErrorCode())
                .errorMessage(po.getErrorMessage())
                .build();
    }
}
