package org.dxy.infrastructure.converter;

import org.dxy.domain.model.aggregate.Scan;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.ScanId;
import org.dxy.type.constant.ScanStatus;
import org.dxy.type.constant.ScanStep;
import org.dxy.type.po.ScanPO;
import org.mapstruct.Mapper;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface ScanConverter {

    default ScanPO toPO(Scan scan) {
        if (scan == null) return null;
        return ScanPO.builder()
                .id(scan.getScanId() != null ? scan.getScanId().value() : null)
                .currentStep(scan.getCurrentStep() != null ? scan.getCurrentStep().name() : null)
                .status(scan.getStatus() != null ? scan.getStatus().name() : null)
                .discId(scan.getDiscId() != null ? scan.getDiscId().value() : null)
                .driveId(scan.getDriveId() != null ? scan.getDriveId().value() : null)
                .errorCode(scan.getErrorCode())
                .errorReason(scan.getErrorReason())
                .build();
    }

    default Scan toDomain(ScanPO po) {
        if (po == null) return null;
        return Scan.builder()
                .scanId(po.getId() != null ? ScanId.of(po.getId()) : null)
                .currentStep(po.getCurrentStep() != null ? ScanStep.valueOf(po.getCurrentStep()) : null)
                .status(po.getStatus() != null ? ScanStatus.valueOf(po.getStatus()) : null)
                .discId(po.getDiscId() != null ? DiscId.of(po.getDiscId()) : null)
                .driveId(po.getDriveId() != null ? DriveId.of(po.getDriveId()) : null)
                .errorCode(po.getErrorCode())
                .errorReason(po.getErrorReason())
                .build();
    }
}
