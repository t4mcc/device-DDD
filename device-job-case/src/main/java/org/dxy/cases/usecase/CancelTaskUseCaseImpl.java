package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.CancelTaskUseCase;
import org.dxy.domain.command.task.CancelTaskCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.type.dto.device.TaskResult;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
public class CancelTaskUseCaseImpl implements CancelTaskUseCase {

    private final TaskRepository taskRepository;
    private final EventBus eventBus;
    private final TransactionTemplate transactionTemplate;

    public CancelTaskUseCaseImpl(TaskRepository taskRepository,
                                 EventBus eventBus,
                                 org.springframework.transaction.PlatformTransactionManager transactionManager) {
        this.taskRepository = taskRepository;
        this.eventBus = eventBus;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Override
    public TaskResult execute(CancelTaskCommand command) {
        Task task = transactionTemplate.execute(status -> {
            Task loadedTask = taskRepository.getById(command.taskId()).orElse(null);
            if (loadedTask == null) {
                throw new IllegalArgumentException("任务不存在: " + command.taskId());
            }

            loadedTask.cancel();
            taskRepository.update(loadedTask);

            List<DomainEvent> events = new ArrayList<>(loadedTask.pullEvents());
            List<DomainEvent> eventsCopy = new ArrayList<>(events);
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    eventsCopy.forEach(eventBus::post);
                }
            });

            log.info("[Task] 任务取消 | taskId={}", command.taskId().value());
            return loadedTask;
        });

        return TaskResult.builder()
                .taskId(task.getTaskId().value())
                .taskType(task.getTaskType().name())
                .state(task.getState().name())
                .step(task.getCurrentStep().name())
                .build();
    }
}