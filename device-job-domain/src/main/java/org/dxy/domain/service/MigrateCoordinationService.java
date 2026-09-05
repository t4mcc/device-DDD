package org.dxy.domain.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Migrate;
import org.dxy.domain.model.vo.AcquiredResources;
import org.dxy.domain.model.vo.id.MigrateId;
import org.dxy.domain.model.vo.id.PolicyId;
import org.dxy.domain.port.repository.BurnResourceRepository;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class MigrateCoordinationService {

    private final BurnResourceRepository burnResourceRepository;

    public MigrateResult startMigrate(MigrateId migrateId, PolicyId policyId) {
        log.info("[MigrateCoordination] 开始协调 | migrateId={}, policyId={}", migrateId.value(), policyId.value());

        AcquiredResources resources = burnResourceRepository.acquireResources()
                .orElseThrow(NoAvailableResourceException::new);

        Disc disc = resources.disc();
        Drive drive = resources.drive();

        Migrate migrate = Migrate.allocateResources(migrateId, policyId, disc.getDiscId(), drive.getDriveId());

        log.info("[MigrateCoordination] 资源分配成功 | migrateId={}, discId={}, driveId={}",
                migrateId.value(), disc.getDiscId().value(), drive.getDriveId().value());

        return new MigrateResult(migrate, disc, drive);
    }

    public record MigrateResult(Migrate migrate, Disc disc, Drive drive) {}

    public static class NoAvailableResourceException extends RuntimeException {
        public NoAvailableResourceException() {
            super("no available disc or drive");
        }
    }
}
