package org.dxy.domain.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Scan;
import org.dxy.domain.model.vo.AcquiredResources;
import org.dxy.domain.model.vo.id.ScanId;
import org.dxy.domain.port.repository.BurnResourceRepository;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ScanCoordinationService {

    private final BurnResourceRepository burnResourceRepository;

    public ScanResult startScan(ScanId scanId) {
        log.info("[ScanCoordination] 开始协调 | scanId={}", scanId.value());

        AcquiredResources resources = burnResourceRepository.acquireResources()
                .orElseThrow(NoAvailableResourceException::new);

        Disc disc = resources.disc();
        Drive drive = resources.drive();

        Scan scan = Scan.allocateResources(scanId, disc.getDiscId(), drive.getDriveId());

        log.info("[ScanCoordination] 资源分配成功 | scanId={}, discId={}, driveId={}",
                scanId.value(), disc.getDiscId().value(), drive.getDriveId().value());

        return new ScanResult(scan, disc, drive);
    }

    public record ScanResult(Scan scan, Disc disc, Drive drive) {}

    public static class NoAvailableResourceException extends RuntimeException {
        public NoAvailableResourceException() {
            super("no available disc or drive");
        }
    }
}
