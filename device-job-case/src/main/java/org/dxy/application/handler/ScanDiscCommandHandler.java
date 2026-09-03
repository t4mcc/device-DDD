package org.dxy.application.handler;

import com.google.common.eventbus.EventBus;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.command.scan.ScanDiscCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Scan;
import org.dxy.domain.port.repository.ScanRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component("ScanDiscCommand")
public class ScanDiscCommandHandler implements CommandHandler<ScanDiscCommand> {

    private final ScanRepository scanRepository;

    @Autowired @Lazy
    private EventBus eventBus;

    public ScanDiscCommandHandler(ScanRepository scanRepository) {
        this.scanRepository = scanRepository;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handle(ScanDiscCommand command) {
        log.info("[Handler] 扫描 | scanId={}, discId={}, driveId={}",
                command.scanId().value(), command.discId().value(), command.driveId().value());

        Scan scan = scanRepository.getById(command.scanId());
        if (scan == null) {
            log.warn("[Handler] Scan 不存在 | scanId={}", command.scanId().value());
            return;
        }

        scan.scan();
        scanRepository.update(scan);

        List<DomainEvent> events = new ArrayList<>(scan.pullEvents());
        List<DomainEvent> eventsCopy = new ArrayList<>(events);
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        eventsCopy.forEach(eventBus::post);
                    }
                });
    }
}
