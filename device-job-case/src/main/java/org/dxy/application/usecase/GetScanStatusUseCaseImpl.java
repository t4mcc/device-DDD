package org.dxy.application.usecase;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.port.in.query.GetScanStatusUseCase;
import org.dxy.domain.model.aggregate.Scan;
import org.dxy.domain.model.vo.id.ScanId;
import org.dxy.domain.port.repository.ScanRepository;
import org.dxy.type.dto.device.GetScanStatusInput;
import org.dxy.type.dto.device.ScanResult;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class GetScanStatusUseCaseImpl implements GetScanStatusUseCase {

    private final ScanRepository scanRepository;

    @Override
    public ScanResult execute(GetScanStatusInput input) {
        ScanId scanId = ScanId.of(input.getScanId());
        Scan scan = scanRepository.getById(scanId);

        return ScanResult.builder()
                .scanId(scan.getScanId().value())
                .step(scan.getCurrentStep().name())
                .status(scan.getStatus().name())
                .discId(scan.getDiscId() != null ? scan.getDiscId().value() : null)
                .driveId(scan.getDriveId() != null ? scan.getDriveId().value() : null)
                .errorCode(scan.getErrorCode())
                .errorReason(scan.getErrorReason())
                .build();
    }
}
