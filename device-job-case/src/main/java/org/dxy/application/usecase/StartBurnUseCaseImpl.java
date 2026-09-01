package org.dxy.application.usecase;

import com.google.common.eventbus.EventBus;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.port.in.command.StartBurnUseCase;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Burn;
import org.dxy.domain.model.vo.id.BurnId;
import org.dxy.domain.port.repository.BurnRepository;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.domain.service.BurnCoordinationService;
import org.dxy.type.constant.BurnStatus;
import org.dxy.type.dto.device.BurnResult;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
public class StartBurnUseCaseImpl implements StartBurnUseCase {

    private final BurnRepository burnRepository;
    private final BurnCoordinationService burnCoordinationService;
    private final IdGenerator idGenerator;
    private final EventBus eventBus;
    private final TransactionTemplate transactionTemplate;

    public StartBurnUseCaseImpl(BurnRepository burnRepository,
                                BurnCoordinationService burnCoordinationService,
                                IdGenerator idGenerator,
                                EventBus eventBus,
                                PlatformTransactionManager transactionManager) {
        this.burnRepository = burnRepository;
        this.burnCoordinationService = burnCoordinationService;
        this.idGenerator = idGenerator;
        this.eventBus = eventBus;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Override
    public BurnResult execute() {
        BurnId burnId = BurnId.of(idGenerator.generateId());

        Burn burn;
        try {
            burn = transactionTemplate.execute(status -> {
                BurnCoordinationService.BurnResult result = burnCoordinationService.startBurn(burnId);
                burnRepository.save(result.process());
                publishEvents(result);
                log.info("[Burn] 流程创建 | burnId={}", burnId.value());
                return result.process();
            });
        } catch (BurnCoordinationService.NoAvailableResourceException e) {
            log.warn("[Burn] 资源分配失败，流程回滚 | burnId={}, reason={}", burnId.value(), e.getMessage());
            burn = transactionTemplate.execute(status -> {
                Burn failed = Burn.builder()
                        .burnId(burnId)
                        .status(BurnStatus.FAILED)
                        .errorCode("NO_RESOURCE")
                        .errorReason(e.getMessage())
                        .build();
                burnRepository.save(failed);
                return failed;
            });
        }

        return BurnResult.builder()
                .burnId(burn.getBurnId().value())
                .step(burn.getCurrentStep() != null ? burn.getCurrentStep().name() : null)
                .status(burn.getStatus().name())
                .discId(burn.getDiscId() != null ? burn.getDiscId().value() : null)
                .driveId(burn.getDriveId() != null ? burn.getDriveId().value() : null)
                .errorCode(burn.getErrorCode())
                .errorReason(burn.getErrorReason())
                .build();
    }

    private void publishEvents(BurnCoordinationService.BurnResult result) {
        List<DomainEvent> events = new ArrayList<>();
        events.addAll(result.process().pullEvents());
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
