package org.dxy.infrastructure.converter;

import org.dxy.domain.model.aggregate.process.Burn;
import org.dxy.domain.model.aggregate.process.Fetch;
import org.dxy.domain.model.aggregate.process.Flip;
import org.dxy.domain.model.aggregate.process.Move;
import org.dxy.domain.model.aggregate.process.Scan;
import org.dxy.type.po.ProcessPO;
import org.springframework.stereotype.Component;

/**
 * 转换器：各流程聚合 -> 统一流程表。
 */
@Component
public class ProcessRecordConverter {

    public ProcessPO toPO(Burn process) {
        return base(process.getBurnId().value(), process.getTaskId().value(),
                process.getProcessType().name(), process.getStatus())
                .discId(value(process.getDiscId()))
                .driveId(value(process.getDriveId()))
                .logicalDiscId(value(process.getLogicalDiscId()))
                .build();
    }

    public ProcessPO toPO(Scan process) {
        return base(process.getScanId().value(), process.getTaskId().value(),
                process.getProcessType().name(), process.getStatus())
                .discId(value(process.getDiscId()))
                .driveId(value(process.getDriveId()))
                .build();
    }

    public ProcessPO toPO(Move process) {
        return base(process.getMoveId().value(), process.getTaskId().value(),
                process.getProcessType().name(), process.getStatus())
                .discId(value(process.getDiscId()))
                .deviceId(value(process.getDeviceId()))
                .sourceLocation(process.getSourceLocation())
                .targetLocation(process.getTargetLocation())
                .attemptCount(process.getAttemptCount())
                .build();
    }

    public ProcessPO toPO(Fetch process) {
        return base(process.getFetchId().value(), process.getTaskId().value(),
                process.getProcessType().name(), process.getStatus())
                .discId(value(process.getDiscId()))
                .driveId(value(process.getDriveId()))
                .logicalDiscId(value(process.getLogicalDiscId()))
                .build();
    }

    public ProcessPO toPO(Flip process) {
        return base(process.getFlipId().value(), process.getTaskId().value(),
                process.getProcessType().name(), process.getStatus())
                .discId(value(process.getDiscId()))
                .side(process.getSide())
                .build();
    }

    private ProcessPO.ProcessPOBuilder base(Long id, Long taskId, String type,
                                                        org.dxy.domain.model.vo.ProcessStatus status) {
        return ProcessPO.builder()
                .id(id)
                .taskId(taskId)
                .processType(type)
                .status(status != null ? status.name() : null)
                .attemptCount(0);
    }

    private Long value(Object id) {
        if (id == null) {
            return null;
        }
        if (id instanceof org.dxy.domain.model.vo.id.DiscId discId) {
            return discId.value();
        }
        if (id instanceof org.dxy.domain.model.vo.id.DriveId driveId) {
            return driveId.value();
        }
        if (id instanceof org.dxy.domain.model.vo.id.LogicalDiscId logicalDiscId) {
            return logicalDiscId.value();
        }
        if (id instanceof org.dxy.domain.model.vo.id.DeviceId deviceId) {
            return deviceId.value();
        }
        return null;
    }
}
