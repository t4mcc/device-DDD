package org.dxy.application.listener;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.command.burn.MigrateFailedCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.event.burn.MigrateFailedEvent;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class MigrateFailedListener implements EventListener<MigrateFailedEvent> {

    private final TaskRepository taskRepository;
    private final DriveRepository driveRepository;
    @Lazy @Autowired private EventBus eventBus;

    @Override
    @Subscribe
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void on(MigrateFailedEvent event) {
        Task task = taskRepository.load(event.taskId());
        Drive drive = driveRepository.getById(event.driveId());

        task.handle(MigrateFailedCommand.builder()
                .taskId(event.taskId()).discId(event.discId()).driveId(event.driveId())
                .errorCode(event.errorCode()).errorReason(event.errorReason()).build());

        taskRepository.update(task);
        driveRepository.update(drive);

        List<DomainEvent> events = task.pullEvents();
        if (!events.isEmpty()) eventBus.post(events);
    }
}
