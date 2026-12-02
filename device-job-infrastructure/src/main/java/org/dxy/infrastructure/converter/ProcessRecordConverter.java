package org.dxy.infrastructure.converter;

import org.dxy.domain.model.aggregate.process.Burn;
import org.dxy.domain.model.aggregate.process.Fetch;
import org.dxy.domain.model.aggregate.process.Flip;
import org.dxy.domain.model.aggregate.process.Move;
import org.dxy.domain.model.aggregate.process.ProcessRecord;
import org.dxy.domain.model.aggregate.process.Scan;
import org.dxy.domain.model.vo.ProcessStatus;
import org.dxy.domain.model.vo.ProcessType;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.po.ProcessRecordPO;
import org.springframework.stereotype.Component;

/**
 * 转换器：统一流程记录 PO 与 Burn/Scan/Move/Fetch/Flip 聚合。
 */
@Component
public class ProcessRecordConverter {

    public ProcessRecordPO toPO(ProcessRecord process) {
        ProcessRecordPO.ProcessRecordPOBuilder builder = ProcessRecordPO.builder()
                .id(process.getProcessId())
                .taskId(process.getTaskId().value())
                .processType(process.getProcessType().name())
                .status(process.getStatus() != null ? process.getStatus().name() : null)
                .attemptCount(0);
        if (process instanceof Burn burn) {
            builder.discId(value(burn.getDiscId()))
                    .driveId(value(burn.getDriveId()))
                    .logicalDiscId(value(burn.getLogicalDiscId()));
        } else if (process instanceof Scan scan) {
            builder.discId(value(scan.getDiscId()))
                    .driveId(value(scan.getDriveId()));
        } else if (process instanceof Move move) {
            builder.discId(value(move.getDiscId()))
                    .deviceId(value(move.getDeviceId()))
                    .sourceLocation(move.getSourceLocation())
                    .targetLocation(move.getTargetLocation())
                    .attemptCount(move.getAttemptCount());
        } else if (process instanceof Fetch fetch) {
            builder.discId(value(fetch.getDiscId()))
                    .driveId(value(fetch.getDriveId()))
                    .logicalDiscId(value(fetch.getLogicalDiscId()));
        } else if (process instanceof Flip flip) {
            builder.discId(value(flip.getDiscId()))
                    .side(flip.getSide());
        }
        return builder.build();
    }

    public ProcessRecord toDomain(ProcessRecordPO po) {
        if (po == null || po.getProcessType() == null) {
            return null;
        }
        ProcessType type = ProcessType.valueOf(po.getProcessType());
        ProcessStatus status = po.getStatus() != null ? ProcessStatus.valueOf(po.getStatus()) : null;
        TaskId taskId = TaskId.builder().value(po.getTaskId()).build();
        DiscId discId = po.getDiscId() != null ? DiscId.builder().value(po.getDiscId()).build() : null;
        DriveId driveId = po.getDriveId() != null ? DriveId.builder().value(po.getDriveId()).build() : null;
        LogicalDiscId logicalDiscId = po.getLogicalDiscId() != null
                ? LogicalDiscId.builder().value(po.getLogicalDiscId()).build() : null;
        return switch (type) {
            case BURN -> Burn.load(po.getId(), taskId, discId, driveId, logicalDiscId, status);
            case SCAN -> Scan.load(po.getId(), taskId, discId, driveId, status);
            case MOVE -> Move.load(po.getId(), taskId, discId,
                    po.getDeviceId() != null ? DeviceId.builder().value(po.getDeviceId()).build() : null,
                    po.getSourceLocation(), po.getTargetLocation(),
                    po.getAttemptCount() != null ? po.getAttemptCount() : 0, status);
            case FETCH -> Fetch.load(po.getId(), taskId, discId, driveId, logicalDiscId, status);
            case FLIP -> Flip.load(po.getId(), taskId, discId, po.getSide(), status);
        };
    }

    private Long value(Object id) {
        if (id == null) {
            return null;
        }
        if (id instanceof DiscId discId) {
            return discId.value();
        }
        if (id instanceof DriveId driveId) {
            return driveId.value();
        }
        if (id instanceof LogicalDiscId logicalDiscId) {
            return logicalDiscId.value();
        }
        if (id instanceof DeviceId deviceId) {
            return deviceId.value();
        }
        return null;
    }
}
