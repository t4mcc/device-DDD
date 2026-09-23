package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.CreateTaskUseCase;
import org.dxy.domain.command.task.CreateBurnTaskCommand;
import org.dxy.domain.command.task.CreateMigrateTaskCommand;
import org.dxy.domain.command.task.CreateMoveTaskCommand;
import org.dxy.domain.command.task.CreateScanTaskCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.saga.TaskDispatcher;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.type.dto.device.TaskResult;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class CreateTaskUseCaseImpl implements CreateTaskUseCase {

    private final TaskRepository taskRepository;
    private final TaskDispatcher taskDispatcher;
    private final IdGenerator idGenerator;
    private final EventBus eventBus;

    @Override
    public TaskResult createBurn(CreateBurnTaskCommand command) {
        TaskId taskId = resolveId(command.taskId());
        Task task = Task.createBurn(taskId, command.businessSource(), command.targetDriveId());
        return start(task);
    }

    @Override
    public TaskResult createScan(CreateScanTaskCommand command) {
        TaskId taskId = resolveId(command.taskId());
        Task task = Task.createScan(taskId, command.businessSource(), command.targetDriveId());
        return start(task);
    }

    @Override
    public TaskResult createMigrate(CreateMigrateTaskCommand command) {
        TaskId taskId = resolveId(command.taskId());
        Task task = Task.createMigrate(taskId, command.businessSource(), command.targetDriveId());
        return start(task);
    }

    @Override
    public TaskResult createMove(CreateMoveTaskCommand command) {
        TaskId taskId = resolveId(command.taskId());
        Task task = Task.createMove(taskId, command.businessSource(), command.sourceLocation(), command.targetLocation());
        return start(task);
    }

    private TaskId resolveId(TaskId taskId) {
        return taskId != null ? taskId : TaskId.builder().value(idGenerator.generateId()).build();
    }

    private TaskResult start(Task task) {
        taskRepository.save(task);
        for (DomainEvent event : task.pullEvents()) {
            eventBus.post(event);
        }
        taskDispatcher.dispatch(task);

        log.info("[CreateTask] task started | taskId={}, taskType={}, status={}",
                task.getTaskId().value(), task.getTaskType(), task.getStatus());
        return TaskResult.builder()
                .taskId(task.getTaskId().value())
                .taskType(task.getTaskType().name())
                .status(task.getStatus().name())
                .build();
    }
}
