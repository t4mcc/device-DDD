package org.dxy.application.handler;

import com.google.common.eventbus.EventBus;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.command.burn.MoveDiscCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.service.MoveDiscDomainService;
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
@Component("MoveDiscCommand")
public class MoveDiscCommandHandler implements CommandHandler<MoveDiscCommand> {

    private final MoveDiscDomainService moveDiscDomainService;

    @Autowired @Lazy
    private EventBus eventBus;

    public MoveDiscCommandHandler(MoveDiscDomainService moveDiscDomainService) {
        this.moveDiscDomainService = moveDiscDomainService;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handle(MoveDiscCommand command) {
        log.info("[Handler] 移盘 | burnId={}, discId={}, driveId={}",
                command.burnId().value(), command.discId().value(), command.driveId().value());

        MoveDiscDomainService.MoveResult result = moveDiscDomainService.move(
                command.burnId(), command.discId(), command.driveId());

        if (result.deviceResult().isSuccess()) {
            List<DomainEvent> events = new ArrayList<>();
            events.addAll(result.process().pullEvents());
            events.addAll(result.disc().pullEvents());
            events.addAll(result.drive().pullEvents());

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
}
