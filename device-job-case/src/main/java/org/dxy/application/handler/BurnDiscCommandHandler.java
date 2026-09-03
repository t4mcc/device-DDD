package org.dxy.application.handler;

import com.google.common.eventbus.EventBus;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.command.burn.BurnDiscCommand;
import org.dxy.domain.command.transport.CreateTransportJobCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.Location;
import org.dxy.domain.service.BurnDiscDomainService;
import org.dxy.type.constant.JobType;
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
@Component("BurnDiscCommand")
public class BurnDiscCommandHandler implements CommandHandler<BurnDiscCommand> {

    private final BurnDiscDomainService burnDiscDomainService;

    @Autowired @Lazy
    private CommandDispatcher dispatcher;

    @Autowired @Lazy
    private EventBus eventBus;

    public BurnDiscCommandHandler(BurnDiscDomainService burnDiscDomainService) {
        this.burnDiscDomainService = burnDiscDomainService;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handle(BurnDiscCommand command) {
        log.info("[Handler] 刻录 | burnId={}, discId={}, driveId={}",
                command.burnId().value(), command.discId().value(), command.driveId().value());

        BurnDiscDomainService.BurnResult result = burnDiscDomainService.burn(
                command.burnId(), command.discId(), command.driveId());

        if (result.deviceResult().isSuccess()) {
            List<DomainEvent> events = new ArrayList<>();
            events.addAll(result.process().pullEvents());
            events.addAll(result.drive().pullEvents());

            List<DomainEvent> eventsCopy = new ArrayList<>(events);
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            eventsCopy.forEach(eventBus::post);
                        }
                    });
        } else {
            log.warn("[Handler] 刻录失败 | burnId={}, error={}",
                    command.burnId().value(), result.deviceResult().getMessage());
            dispatcher.dispatch(CreateTransportJobCommand.builder()
                    .source(Location.drive(command.driveId().value()))
                    .target(Location.slot(0L))
                    .jobType(JobType.BURN_RETURN)
                    .correlationId(command.burnId().value())
                    .build());
        }
    }
}
