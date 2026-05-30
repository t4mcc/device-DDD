package org.dxy.application.listener;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.command.burn.DiscMoveSucceededCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.event.burn.DiscMoveSucceededEvent;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class DiscMoveSucceededListener implements EventListener<DiscMoveSucceededEvent> {

    private final TaskRepository taskRepository;
    private final DiscRepository discRepository;
    private final DriveRepository driveRepository;
    @Lazy @Autowired private EventBus eventBus;

    @Override
    @Subscribe
    @Transactional
    public void on(DiscMoveSucceededEvent event) {
        Task task = taskRepository.load(event.taskId());
        Disc disc = discRepository.getById(event.discId());
        Drive drive = driveRepository.getById(event.driveId());

        task.handle(DiscMoveSucceededCommand.builder()
                .taskId(event.taskId()).discId(event.discId()).driveId(event.driveId()).build());
        disc.moveIn(event.driveId());
        drive.discInserted(event.discId());

        taskRepository.update(task);
        discRepository.update(disc);
        driveRepository.update(drive);

        List<DomainEvent> events = task.pullEvents();
        if (!events.isEmpty()) eventBus.post(events);
    }
}
