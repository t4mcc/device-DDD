package org.dxy.application.handler;

import com.google.common.eventbus.EventBus;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.command.transport.CreateTransportJobCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.TransportJob;
import org.dxy.domain.model.vo.id.JobId;
import org.dxy.domain.port.repository.TransportJobRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

@Slf4j
@Component("CreateTransportJobCommand")
public class CreateTransportJobCommandHandler implements CommandHandler<CreateTransportJobCommand> {

    private static final AtomicLong JOB_ID_SEQ = new AtomicLong(1);
    private final TransportJobRepository transportJobRepository;

    @Autowired @Lazy
    private EventBus eventBus;

    public CreateTransportJobCommandHandler(TransportJobRepository transportJobRepository) {
        this.transportJobRepository = transportJobRepository;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handle(CreateTransportJobCommand command) {
        log.info("[Handler] 创建运输任务 | jobType={}, correlationId={}, source={}, target={}",
                command.jobType(), command.correlationId(),
                command.source().getType(), command.target().getType());

        TransportJob job = TransportJob.create(
                JobId.of(JOB_ID_SEQ.getAndIncrement()),
                command.jobType(),
                null,
                command.source(),
                command.target(),
                command.correlationId(),
                3
        );

        transportJobRepository.save(job);

        List<DomainEvent> events = new ArrayList<>(job.pullEvents());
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
