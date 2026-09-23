package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.CancelTaskUseCase;
import org.dxy.domain.command.task.CancelTaskCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.policy.CompensationPolicy;
import org.dxy.domain.port.repository.TaskRepository;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class CancelTaskUseCaseImpl implements CancelTaskUseCase {

    private final TaskRepository taskRepository;
    private final CompensationPolicy compensationPolicy;
    private final EventBus eventBus;

    @Override
    public void execute(CancelTaskCommand command) {
        taskRepository.getById(command.taskId()).ifPresent(task -> {
            task.cancel(command.reason());
            taskRepository.update(task);
            for (DomainEvent event : task.pullEvents()) {
                eventBus.post(event);
            }
        });
        compensationPolicy.onCancelled(command.taskId());
        log.info("[CancelTask] task cancelled | taskId={}", command.taskId().value());
    }
}
