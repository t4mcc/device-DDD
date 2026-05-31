package org.dxy.application.listener;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.command.burn.CleanFailedCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.event.burn.CleanFailedEvent;
import org.dxy.domain.model.aggregate.Task;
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
public class CleanFailedListener implements EventListener<CleanFailedEvent> {

    private final TaskRepository taskRepository;
    @Lazy @Autowired private EventBus eventBus;

    @Override
    @Subscribe
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void on(CleanFailedEvent event) {
        Task task = taskRepository.load(event.taskId());

        task.handle(CleanFailedCommand.builder()
                .taskId(event.taskId()).discId(event.discId()).driveId(event.driveId())
                .errorCode(event.errorCode()).errorReason(event.errorReason()).build());

        taskRepository.update(task);

        List<DomainEvent> events = task.pullEvents();
        if (!events.isEmpty()) eventBus.post(events);
    }
}
