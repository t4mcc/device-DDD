package org.dxy.infrastructure.converter;

import org.dxy.domain.model.aggregate.process.Process;
import org.dxy.domain.model.aggregate.process.spec.BurnProcessSpec;
import org.dxy.domain.model.aggregate.process.spec.FetchProcessSpec;
import org.dxy.domain.model.aggregate.process.spec.FlipProcessSpec;
import org.dxy.domain.model.aggregate.process.spec.MoveProcessSpec;
import org.dxy.domain.model.aggregate.process.spec.ProcessSpec;
import org.dxy.domain.model.aggregate.process.spec.ScanProcessSpec;
import org.dxy.domain.model.vo.ProcessStatus;
import org.dxy.domain.model.vo.ProcessType;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.model.vo.id.ProcessId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.po.ProcessPO;
import org.springframework.stereotype.Component;

/**
 * 转换器：通用流程聚合 <-> 统一流程表。
 */
@Component
public class ProcessConverter {

    public ProcessPO toPO(Process process) {
        ProcessPO.ProcessPOBuilder builder = ProcessPO.builder()
                .id(process.getProcessId().value())
                .taskId(process.getTaskId().value())
                .processType(process.getProcessType().name())
                .status(process.getStatus() != null ? process.getStatus().name() : null)
                .attemptCount(process.getAttemptCount());

        ProcessSpec spec = process.getSpec();
        if (spec instanceof BurnProcessSpec burn) {
            builder.discId(value(burn.discId()))
                    .driveId(value(burn.driveId()))
                    .logicalDiscId(value(burn.logicalDiscId()));
        } else if (spec instanceof ScanProcessSpec scan) {
            builder.discId(value(scan.discId()))
                    .driveId(value(scan.driveId()));
        } else if (spec instanceof MoveProcessSpec move) {
            builder.discId(value(move.discId()))
                    .deviceId(value(move.deviceId()))
                    .sourceLocation(move.sourceLocation())
                    .targetLocation(move.targetLocation());
        } else if (spec instanceof FetchProcessSpec fetch) {
            builder.discId(value(fetch.discId()))
                    .driveId(value(fetch.driveId()))
                    .logicalDiscId(value(fetch.logicalDiscId()));
        } else if (spec instanceof FlipProcessSpec flip) {
            builder.discId(value(flip.discId()))
                    .side(flip.side());
        } else {
            throw new IllegalArgumentException("未知流程规格: " + spec.getClass().getName());
        }
        return builder.build();
    }

    public Process toDomain(ProcessPO po) {
        if (po == null) {
            return null;
        }
        ProcessType type = ProcessType.valueOf(po.getProcessType());
        ProcessSpec spec = switch (type) {
            case BURN -> new BurnProcessSpec(discId(po.getDiscId()), driveId(po.getDriveId()),
                    logicalDiscId(po.getLogicalDiscId()));
            case SCAN -> new ScanProcessSpec(discId(po.getDiscId()), driveId(po.getDriveId()));
            case MOVE -> new MoveProcessSpec(discId(po.getDiscId()), deviceId(po.getDeviceId()),
                    po.getSourceLocation(), po.getTargetLocation());
            case FETCH -> new FetchProcessSpec(discId(po.getDiscId()), driveId(po.getDriveId()),
                    logicalDiscId(po.getLogicalDiscId()));
            case FLIP -> new FlipProcessSpec(discId(po.getDiscId()), po.getSide());
        };
        return Process.load(processId(po.getId()), taskId(po.getTaskId()), spec,
                po.getStatus() != null ? ProcessStatus.valueOf(po.getStatus()) : ProcessStatus.RUNNING,
                po.getAttemptCount() != null ? po.getAttemptCount() : 0);
    }

    private Long value(DiscId id) {
        return id != null ? id.value() : null;
    }

    private Long value(DriveId id) {
        return id != null ? id.value() : null;
    }

    private Long value(DeviceId id) {
        return id != null ? id.value() : null;
    }

    private Long value(LogicalDiscId id) {
        return id != null ? id.value() : null;
    }

    private DiscId discId(Long value) {
        return value != null ? DiscId.builder().value(value).build() : null;
    }

    private DriveId driveId(Long value) {
        return value != null ? DriveId.builder().value(value).build() : null;
    }

    private DeviceId deviceId(Long value) {
        return value != null ? DeviceId.builder().value(value).build() : null;
    }

    private LogicalDiscId logicalDiscId(Long value) {
        return value != null ? LogicalDiscId.builder().value(value).build() : null;
    }

    private ProcessId processId(Long value) {
        return ProcessId.builder().value(value).build();
    }

    private TaskId taskId(Long value) {
        return TaskId.builder().value(value).build();
    }
}
