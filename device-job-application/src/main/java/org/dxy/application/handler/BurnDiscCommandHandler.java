package org.dxy.application.handler;

import com.google.common.eventbus.EventBus;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.port.DeviceExecution;
import org.dxy.domain.command.burn.BurnDiscCommand;
import org.dxy.domain.command.burn.ReturnDiscCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.BurnProcess;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.port.repository.BurnProcessRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.type.dto.DeviceResult;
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

    private final BurnProcessRepository burnProcessRepository;
    private final DriveRepository driveRepository;
    private final DeviceExecution deviceExecution;

    @Autowired @Lazy
    private CommandDispatcher dispatcher;

    @Autowired @Lazy
    private EventBus eventBus;

    public BurnDiscCommandHandler(BurnProcessRepository burnProcessRepository,
                                   DriveRepository driveRepository, DeviceExecution deviceExecution) {
        this.burnProcessRepository = burnProcessRepository;
        this.driveRepository = driveRepository;
        this.deviceExecution = deviceExecution;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handle(BurnDiscCommand command) {
        log.info("[Handler] 刻录 | processId={}, discId={}, driveId={}",
                command.processId().value(), command.discId().value(), command.driveId().value());

        BurnProcess process = burnProcessRepository.getById(command.processId());
        if (process == null) {
            log.warn("[Handler] 未找到 BurnProcess | processId={}", command.processId().value());
            return;
        }

        Drive drive = driveRepository.getById(command.driveId());

        DeviceResult result = deviceExecution.burn(command.processId(), command.discId(), command.driveId());

        if (result.isSuccess()) {
            drive.confirmCompleted(command.discId(), null, null);
            process.confirmBurned();

            driveRepository.update(drive);
            burnProcessRepository.update(process);

            List<DomainEvent> events = new ArrayList<>(drive.pullEvents());

            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            events.forEach(eventBus::post);
                        }
                    });
        } else {
            log.warn("[Handler] 刻录失败 | processId={}, error={}", command.processId().value(), result.getMessage());
            dispatcher.dispatch(ReturnDiscCommand.builder()
                    .processId(command.processId())
                    .discId(command.discId()).driveId(command.driveId()).build());
            process.fail(result.getErrorCode(), result.getMessage());
            burnProcessRepository.update(process);
        }
    }
}
