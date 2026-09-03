package org.dxy.application.handler;

import com.google.common.eventbus.EventBus;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.command.migrate.FetchDiscCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Migrate;
import org.dxy.domain.port.repository.MigrateRepository;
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
@Component("FetchDiscCommand")
public class FetchDiscCommandHandler implements CommandHandler<FetchDiscCommand> {

    private final MigrateRepository migrateRepository;

    @Autowired @Lazy
    private EventBus eventBus;

    public FetchDiscCommandHandler(MigrateRepository migrateRepository) {
        this.migrateRepository = migrateRepository;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handle(FetchDiscCommand command) {
        log.info("[Handler] 回迁 | migrateId={}, discId={}, driveId={}",
                command.migrateId().value(), command.discId().value(), command.driveId().value());

        Migrate migrate = migrateRepository.getById(command.migrateId());
        if (migrate == null) {
            log.warn("[Handler] Migrate 不存在 | migrateId={}", command.migrateId().value());
            return;
        }

        migrate.fetch();
        migrateRepository.update(migrate);

        List<DomainEvent> events = new ArrayList<>(migrate.pullEvents());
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
