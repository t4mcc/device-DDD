package org.dxy.application.handler;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.command.burn.DiscMoveSucceededCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.TaskRepository;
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
@Component("DiscMoveSucceededCommand")
@RequiredArgsConstructor
public class DiscMoveSucceededCommandHandler
        implements CommandHandler<DiscMoveSucceededCommand> {

    private final TaskRepository taskRepository;
    private final DiscRepository discRepository;
    private final DriveRepository driveRepository;
    @Lazy @Autowired private EventBus eventBus;

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handle(DiscMoveSucceededCommand command) {
        Task task = taskRepository.load(command.taskId());
        Disc disc = discRepository.getById(command.discId());
        Drive drive = driveRepository.getById(command.driveId());

        task.handle(command);
        disc.moveIn(command.driveId());
        drive.discInserted(command.discId());

        taskRepository.update(task);
        discRepository.update(disc);
        driveRepository.update(drive);

        List<DomainEvent> events = new ArrayList<>(task.pullEvents());
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        events.forEach(eventBus::post);
                    }
                });
    }
}
