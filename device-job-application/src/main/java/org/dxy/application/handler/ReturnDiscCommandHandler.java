package org.dxy.application.handler;

import com.google.common.eventbus.EventBus;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.port.DeviceExecution;
import org.dxy.domain.command.burn.ReturnDiscCommand;
import org.dxy.domain.command.task.TaskFailedCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.port.repository.DiscRepository;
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
@Component("ReturnDiscCommand")
public class ReturnDiscCommandHandler implements CommandHandler<ReturnDiscCommand> {

    private final DiscRepository discRepository;
    private final DriveRepository driveRepository;
    private final DeviceExecution deviceExecution;

    @Autowired @Lazy
    private CommandDispatcher dispatcher;

    @Autowired @Lazy
    private EventBus eventBus;

    public ReturnDiscCommandHandler(DiscRepository discRepository, DriveRepository driveRepository, DeviceExecution deviceExecution) {
        this.discRepository = discRepository;
        this.driveRepository = driveRepository;
        this.deviceExecution = deviceExecution;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handle(ReturnDiscCommand command) {
        log.info("[Handler] 还盘 | taskId={}, discId={}, driveId={}",
                command.taskId(), command.discId(), command.driveId());

        Disc disc = discRepository.getById(command.discId());
        Drive drive = driveRepository.getById(command.driveId());

        DeviceResult result = deviceExecution.returnDisc(
                command.taskId(), command.taskType(), command.discId(), command.driveId());

        if (result.isSuccess()) {
            disc.confirmReturned(command.taskId(), command.taskType());
            drive.confirmUnloaded(command.taskId());

            discRepository.update(disc);
            driveRepository.update(drive);

            List<DomainEvent> events = new ArrayList<>();
            events.addAll(disc.pullEvents());
            events.addAll(drive.pullEvents());

            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            events.forEach(eventBus::post);
                        }
                    });
        } else {
            log.warn("[Handler] 还盘失败 | taskId={}, error={}", command.taskId(), result.getMessage());
            dispatcher.dispatch(TaskFailedCommand.builder()
                    .taskId(command.taskId()).taskType(command.taskType())
                    .errorCode(result.getErrorCode()).errorReason(result.getMessage()).build());
        }
    }
}
