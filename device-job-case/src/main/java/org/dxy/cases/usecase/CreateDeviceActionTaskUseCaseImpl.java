package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.CreateDeviceActionTaskUseCase;
import org.dxy.domain.command.task.CreateDeviceActionTaskCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.type.dto.device.TaskResult;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class CreateDeviceActionTaskUseCaseImpl implements CreateDeviceActionTaskUseCase {

    private static final String DEFAULT_SOURCE = "MANUAL";

    private final TaskRepository taskRepository;
    private final DeviceRepository deviceRepository;
    private final IdGenerator idGenerator;
    private final EventBus eventBus;

    @Override
    public TaskResult create(CreateDeviceActionTaskCommand command) {
        Device device = command.deviceId() == null ? null : deviceRepository.load(command.deviceId());
        if (device == null || !device.canDispatch()) {
            throw new IllegalStateException("设备不存在或未激活，不能下发任务");
        }

        TaskId taskId = command.taskId() != null
                ? command.taskId()
                : TaskId.builder().value(idGenerator.generateId()).build();
        String businessSource = command.businessSource() != null ? command.businessSource() : DEFAULT_SOURCE;
        Task task = Task.createDeviceAction(taskId, businessSource, command.taskType(),
                command.deviceId(), command.magazineId(), command.discId(),
                command.driveId(), command.targetLocation());
        task.assignExecutor(command.deviceId());

        taskRepository.save(task);
        for (DomainEvent event : task.pullEvents()) {
            eventBus.post(event);
        }

        Task finished = taskRepository.getById(taskId).orElse(task);
        log.info("[CreateDeviceActionTask] | taskId={}, taskType={}, status={}",
                taskId.value(), command.taskType(), finished.getStatus());
        return TaskResult.builder()
                .taskId(taskId.value())
                .taskType(finished.getTaskType().name())
                .status(finished.getStatus().name())
                .errorCode(finished.getErrorCode())
                .errorReason(finished.getErrorReason())
                .build();
    }
}
