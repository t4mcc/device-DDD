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
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.type.dto.device.TaskResult;
import org.springframework.stereotype.Component;

/**
 * 创建任务：只负责落库并发布 *TaskCreated 事件；
 * 后续流程由 TaskDispatcher/Saga 订阅事件驱动，不再同步编排。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CreateTaskUseCaseImpl implements CreateTaskUseCase {

    private final TaskRepository taskRepository;
    private final IdGenerator idGenerator;
    private final EventBus eventBus;

    @Override
    public TaskResult createBurn(CreateBurnTaskCommand command) {
        Task task = Task.createBurn(resolveId(command.taskId()), command.businessSource(), command.targetDriveId());
        return start(task);
    }

    @Override
    public TaskResult createScan(CreateScanTaskCommand command) {
        Task task = Task.createScan(resolveId(command.taskId()), command.businessSource(), command.targetDriveId());
        return start(task);
    }

    @Override
    public TaskResult createMigrate(CreateMigrateTaskCommand command) {
        Task task = Task.createMigrate(resolveId(command.taskId()), command.businessSource(), command.targetDriveId());
        return start(task);
    }

    @Override
    public TaskResult createMove(CreateMoveTaskCommand command) {
        Task task = Task.createMove(resolveId(command.taskId()), command.businessSource(),
                command.sourceLocation(), command.targetLocation());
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
        log.info("[CreateTask] task created & event published | taskId={}, taskType={}",
                task.getTaskId().value(), task.getTaskType());
        return TaskResult.builder()
                .taskId(task.getTaskId().value())
                .taskType(task.getTaskType().name())
                .status(task.getStatus().name())
                .build();
    }
}
