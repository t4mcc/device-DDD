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
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.type.dto.device.TaskResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 创建任务：只负责落库并发布 *TaskCreated 事件；
 * 后续流程由 TaskDispatcher/Saga 订阅事件驱动，不再同步编排。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CreateTaskUseCaseImpl implements CreateTaskUseCase {

    /** 单设备系统：下发任务前的激活校验针对演示设备（id=1）。 */
    private static final DeviceId DEMO_DEVICE = DeviceId.builder().value(1L).build();
    /** 装盘任务没有业务单号，使用默认来源。 */
    private static final String DEFAULT_MOVE_SOURCE = "MANUAL";

    private final TaskRepository taskRepository;
    private final DeviceRepository deviceRepository;
    private final IdGenerator idGenerator;
    private final EventBus eventBus;

    /** 执行设备 ID（由配置提供，不再写死在业务逻辑里）。 */
    @Value("${device-job.device.id:1}")
    private long deviceId;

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
        Task task = Task.createMove(resolveId(null), DEFAULT_MOVE_SOURCE,
                command.discId(), command.targetDriveId());
        return start(task);
    }

    private TaskId resolveId(TaskId taskId) {
        return taskId != null ? taskId : TaskId.builder().value(idGenerator.generateId()).build();
    }

    private TaskResult start(Task task) {
        Device device = deviceRepository.load(DEMO_DEVICE);
        if (device == null || !device.canDispatch()) {
            throw new IllegalStateException("设备未激活，不能下发任务");
        }
        task.assignExecutor(DeviceId.builder().value(deviceId).build());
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
