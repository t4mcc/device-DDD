package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.RetryTaskUseCase;
import org.dxy.domain.command.task.RetryTaskCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.compensation.RetryPolicy;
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
public class RetryTaskUseCaseImpl implements RetryTaskUseCase {

    private final TaskRepository taskRepository;
    private final RetryPolicy retryPolicy;
    private final EventBus eventBus;
    private final TransactionTemplate transactionTemplate;

    public RetryTaskUseCaseImpl(TaskRepository taskRepository,
                                RetryPolicy retryPolicy,
                                EventBus eventBus,
                                org.springframework.transaction.PlatformTransactionManager transactionManager) {
        this.taskRepository = taskRepository;
        this.retryPolicy = retryPolicy;
        this.eventBus = eventBus;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Override
    public TaskResult execute(RetryTaskCommand command) {
        Task task = transactionTemplate.execute(status -> {
            Task loadedTask = taskRepository.getById(command.taskId()).orElse(null);
            if (loadedTask == null) {
                throw new IllegalArgumentException("任务不存在: " + command.taskId());
            }

            if (!retryPolicy.canRetry(loadedTask)) {
                throw new IllegalStateException("任务无法重试: " + command.taskId());
            }

            retryPolicy.retry(loadedTask);
            taskRepository.update(loadedTask);

            List<DomainEvent> events = new ArrayList<>(loadedTask.pullEvents());
            List<DomainEvent> eventsCopy = new ArrayList<>(events);
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    eventsCopy.forEach(eventBus::post);
                }
            });

            log.info("[Task] 任务重试 | taskId={}", command.taskId().value());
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