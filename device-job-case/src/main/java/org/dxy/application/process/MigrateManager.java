package org.dxy.application.process;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.handler.CommandDispatcher;
import org.dxy.domain.command.migrate.FetchDiscCommand;
import org.dxy.domain.command.transport.CreateTransportJobCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.event.migrate.MigrateFetchedEvent;
import org.dxy.domain.event.migrate.MigrateMovedEvent;
import org.dxy.domain.event.migrate.MigrateResourcesAllocatedEvent;
import org.dxy.domain.event.migrate.MigrateReturnedEvent;
import org.dxy.domain.event.transport.TransportJobCompletedEvent;
import org.dxy.domain.model.aggregate.Migrate;
import org.dxy.domain.model.entity.Policy;
import org.dxy.domain.model.vo.Location;
import org.dxy.domain.model.vo.id.MigrateId;
import org.dxy.domain.port.repository.MigrateRepository;
import org.dxy.domain.port.repository.PolicyRepository;
import org.dxy.type.constant.JobType;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class MigrateManager {

    private final CommandDispatcher dispatcher;
    private final MigrateRepository migrateRepository;
    private final PolicyRepository policyRepository;
    private final EventBus eventBus;

    @Subscribe
    public void on(MigrateResourcesAllocatedEvent event) {
        log.info("[MigrateManager] 资源已分配 | migrateId={}, discId={}, driveId={}",
                event.migrateId().value(), event.discId().value(), event.driveId().value());

        dispatcher.dispatch(CreateTransportJobCommand.builder()
                .source(Location.slot(0L))
                .target(Location.drive(event.driveId().value()))
                .jobType(JobType.MIGRATE_MOVE)
                .correlationId(event.migrateId().value())
                .build());
    }

    @Subscribe
    @Transactional
    public void on(TransportJobCompletedEvent event) {
        Long correlationId = event.correlationId();
        if (correlationId == null) return;

        Migrate migrate = migrateRepository.getById(MigrateId.of(correlationId));
        if (migrate == null) return;

        switch (event.jobType()) {
            case MIGRATE_MOVE -> {
                log.info("[MigrateManager] 物理移盘完成 → 推进 Migrate | migrateId={}", correlationId);
                migrate.move();
                migrateRepository.update(migrate);
                dispatcher.dispatch(FetchDiscCommand.builder()
                        .migrateId(migrate.getMigrateId())
                        .discId(migrate.getDiscId())
                        .driveId(migrate.getDriveId())
                        .build());
            }
            case MIGRATE_RETURN -> {
                log.info("[MigrateManager] 物理还盘完成 → 推进 Migrate | migrateId={}", correlationId);
                migrate.returnDisc();
                migrateRepository.update(migrate);
            }
            default -> {}
        }
    }

    @Subscribe
    public void on(MigrateMovedEvent event) {
        log.info("[MigrateManager] Migrate 已推进到 MOVED | migrateId={}", event.migrateId().value());
    }

    @Subscribe
    public void on(MigrateFetchedEvent event) {
        log.info("[MigrateManager] 回迁已成功 | migrateId={}", event.migrateId().value());

        Migrate migrate = migrateRepository.getById(event.migrateId());
        Policy policy = policyRepository.getById(migrate.getPolicyId());

        if (policy.isReturnAfterMigrate()) {
            log.info("[MigrateManager] 策略决定还盘 | migrateId={}", event.migrateId().value());
            dispatcher.dispatch(CreateTransportJobCommand.builder()
                    .source(Location.drive(event.driveId().value()))
                    .target(Location.slot(0L))
                    .jobType(JobType.MIGRATE_RETURN)
                    .correlationId(event.migrateId().value())
                    .build());
        } else {
            log.info("[MigrateManager] 策略决定不还盘，流程结束 | migrateId={}", event.migrateId().value());
            migrate.finish();
            migrateRepository.update(migrate);
        }
    }

    @Subscribe
    public void on(MigrateReturnedEvent event) {
        log.info("[MigrateManager] 流程结束 | migrateId={}", event.migrateId().value());
    }
}
