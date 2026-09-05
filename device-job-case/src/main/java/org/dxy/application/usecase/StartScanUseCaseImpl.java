package org.dxy.application.usecase;

import com.google.common.eventbus.EventBus;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.port.in.command.StartScanUseCase;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Scan;
import org.dxy.domain.model.vo.id.ScanId;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.domain.port.repository.ScanRepository;
import org.dxy.domain.service.ScanCoordinationService;
import org.dxy.type.constant.ScanStatus;
import org.dxy.type.dto.device.ScanResult;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
public class StartScanUseCaseImpl implements StartScanUseCase {

    private final ScanRepository scanRepository;
    private final ScanCoordinationService scanCoordinationService;
    private final IdGenerator idGenerator;
    private final EventBus eventBus;
    private final TransactionTemplate transactionTemplate;

    public StartScanUseCaseImpl(ScanRepository scanRepository,
                                ScanCoordinationService scanCoordinationService,
                                IdGenerator idGenerator,
                                EventBus eventBus,
                                PlatformTransactionManager transactionManager) {
        this.scanRepository = scanRepository;
        this.scanCoordinationService = scanCoordinationService;
        this.idGenerator = idGenerator;
        this.eventBus = eventBus;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Override
    public ScanResult execute() {
        ScanId scanId = ScanId.of(idGenerator.generateId());

        Scan scan;
        try {
            scan = transactionTemplate.execute(status -> {
                ScanCoordinationService.ScanResult result = scanCoordinationService.startScan(scanId);
                scanRepository.save(result.scan());
                publishEvents(result);
                log.info("[Scan] 流程创建 | scanId={}", scanId.value());
                return result.scan();
            });
        } catch (ScanCoordinationService.NoAvailableResourceException e) {
            log.warn("[Scan] 资源分配失败，流程回滚 | scanId={}, reason={}", scanId.value(), e.getMessage());
            scan = transactionTemplate.execute(status -> {
                Scan failed = Scan.builder()
                        .scanId(scanId)
                        .status(ScanStatus.FAILED)
                        .errorCode("NO_RESOURCE")
                        .errorReason(e.getMessage())
                        .build();
                scanRepository.save(failed);
                return failed;
            });
        }

        return ScanResult.builder()
                .scanId(scan.getScanId().value())
                .step(scan.getCurrentStep() != null ? scan.getCurrentStep().name() : null)
                .status(scan.getStatus().name())
                .discId(scan.getDiscId() != null ? scan.getDiscId().value() : null)
                .driveId(scan.getDriveId() != null ? scan.getDriveId().value() : null)
                .errorCode(scan.getErrorCode())
                .errorReason(scan.getErrorReason())
                .build();
    }

    private void publishEvents(ScanCoordinationService.ScanResult result) {
        List<DomainEvent> events = new ArrayList<>();
        events.addAll(result.scan().pullEvents());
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
