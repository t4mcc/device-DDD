package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.StartTaskUseCase;
import org.dxy.domain.command.task.CreateTaskCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.saga.TaskDispatcher;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.IdGenerator;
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
public class StartTaskUseCaseImpl implements StartTaskUseCase {

    private final TaskRepository taskRepository;
    private final TaskDispatcher taskDispatcher;
    private final IdGenerator idGenerator;
    private final EventBus eventBus;
    private final TransactionTemplate transactionTemplate;

    public StartTaskUseCaseImpl(TaskRepository taskRepository,
                                TaskDispatcher taskDispatcher,
                                IdGenerator idGenerator,
                                EventBus eventBus,
                                org.springframework.transaction.PlatformTransactionManager transactionManager) {
        this.taskRepository = taskRepository;
        this.taskDispatcher = taskDispatcher;
        this.idGenerator = idGenerator;
        this.eventBus = eventBus;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Override
    public TaskResult execute(CreateTaskCommand command) {
        TaskId taskId = command.taskId() != null ? command.taskId() : TaskId.builder().value(idGenerator.generateId()).build();

        Task task = transactionTemplate.execute(status -> {
            Task newTask = Task.create(taskId, command.taskType(), command.sourceDiscId(), command.targetDriveId());
            taskRepository.save(newTask);

            List<DomainEvent> events = new ArrayList<>(newTask.pullEvents());
            List<DomainEvent> eventsCopy = new ArrayList<>(events);
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    eventsCopy.forEach(eventBus::post);
                    taskDispatcher.dispatch(newTask);
                }
            });

            log.info("[Task] task created | taskId={}, taskType={}", taskId.value(), command.taskType());
            return newTask;
        });

        return TaskResult.builder()
                .taskId(task.getTaskId().value())
                .taskType(task.getTaskType().name())
                .state(task.getState().name())
                .step(task.getCurrentStep().name())
                .build();
    }
}
