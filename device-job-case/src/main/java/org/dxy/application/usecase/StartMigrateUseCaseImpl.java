package org.dxy.application.usecase;

import com.google.common.eventbus.EventBus;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.port.in.command.StartMigrateUseCase;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Migrate;
import org.dxy.domain.model.vo.id.MigrateId;
import org.dxy.domain.model.vo.id.PolicyId;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.domain.port.repository.MigrateRepository;
import org.dxy.domain.service.MigrateCoordinationService;
import org.dxy.type.constant.MigrateStatus;
import org.dxy.type.dto.device.MigrateResult;
import org.dxy.type.dto.device.StartMigrateRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
public class StartMigrateUseCaseImpl implements StartMigrateUseCase {

    private final MigrateRepository migrateRepository;
    private final MigrateCoordinationService migrateCoordinationService;
    private final IdGenerator idGenerator;
    private final EventBus eventBus;
    private final TransactionTemplate transactionTemplate;

    public StartMigrateUseCaseImpl(MigrateRepository migrateRepository,
                                   MigrateCoordinationService migrateCoordinationService,
                                   IdGenerator idGenerator,
                                   EventBus eventBus,
                                   PlatformTransactionManager transactionManager) {
        this.migrateRepository = migrateRepository;
        this.migrateCoordinationService = migrateCoordinationService;
        this.idGenerator = idGenerator;
        this.eventBus = eventBus;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Override
    public MigrateResult execute(StartMigrateRequest request) {
        MigrateId migrateId = MigrateId.of(idGenerator.generateId());
        PolicyId policyId = PolicyId.of(request.getPolicyId());

        Migrate migrate;
        try {
            migrate = transactionTemplate.execute(status -> {
                MigrateCoordinationService.MigrateResult result =
                        migrateCoordinationService.startMigrate(migrateId, policyId);
                migrateRepository.save(result.migrate());
                publishEvents(result);
                log.info("[Migrate] 流程创建 | migrateId={}", migrateId.value());
                return result.migrate();
            });
        } catch (MigrateCoordinationService.NoAvailableResourceException e) {
            log.warn("[Migrate] 资源分配失败，流程回滚 | migrateId={}, reason={}", migrateId.value(), e.getMessage());
            migrate = transactionTemplate.execute(status -> {
                Migrate failed = Migrate.builder()
                        .migrateId(migrateId)
                        .policyId(policyId)
                        .status(MigrateStatus.FAILED)
                        .errorCode("NO_RESOURCE")
                        .errorReason(e.getMessage())
                        .build();
                migrateRepository.save(failed);
                return failed;
            });
        }

        return MigrateResult.builder()
                .migrateId(migrate.getMigrateId().value())
                .step(migrate.getCurrentStep() != null ? migrate.getCurrentStep().name() : null)
                .status(migrate.getStatus().name())
                .discId(migrate.getDiscId() != null ? migrate.getDiscId().value() : null)
                .driveId(migrate.getDriveId() != null ? migrate.getDriveId().value() : null)
                .errorCode(migrate.getErrorCode())
                .errorReason(migrate.getErrorReason())
                .build();
    }

    private void publishEvents(MigrateCoordinationService.MigrateResult result) {
        List<DomainEvent> events = new ArrayList<>();
        events.addAll(result.migrate().pullEvents());
        events.addAll(result.disc().pullEvents());
        events.addAll(result.drive().pullEvents());

        List<DomainEvent> eventsCopy = new ArrayList<>(events);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                eventsCopy.forEach(eventBus::post);
            }
        });
    }
}
