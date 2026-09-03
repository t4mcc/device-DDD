package org.dxy.application.handler;

import com.google.common.eventbus.EventBus;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.command.transport.ExecuteTransportCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.JobId;
import org.dxy.domain.service.TransportDomainService;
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
@Component("ExecuteTransportCommand")
public class ExecuteTransportCommandHandler implements CommandHandler<ExecuteTransportCommand> {

    private final TransportDomainService transportDomainService;

    @Autowired @Lazy
    private EventBus eventBus;

    public ExecuteTransportCommandHandler(TransportDomainService transportDomainService) {
        this.transportDomainService = transportDomainService;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handle(ExecuteTransportCommand command) {
        log.info("[Handler] 执行搬运 | jobId={}, discId={}, source={}, target={}",
                command.jobId().value(), command.discId().value(),
                command.source().getType(), command.target().getType());

        DriveId driveId = new DriveId(command.target().getResourceId());

        TransportDomainService.TransportResult result = transportDomainService.executeMove(
                command.jobId(), command.discId(), driveId);

        if (result.deviceResult().isSuccess()) {
            List<DomainEvent> events = new ArrayList<>();
            events.addAll(result.job().pullEvents());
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
