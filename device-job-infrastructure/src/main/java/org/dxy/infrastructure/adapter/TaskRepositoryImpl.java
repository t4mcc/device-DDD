package org.dxy.infrastructure.adapter;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.infrastructure.dao.mapper.TaskMapper;
import org.dxy.infrastructure.dao.service.TaskService;
import org.dxy.type.constant.StepStatus;
import org.dxy.type.constant.TaskStatus;
import org.dxy.type.constant.TaskStep;
import org.dxy.type.constant.TaskType;
import org.dxy.type.po.TaskPO;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class TaskRepositoryImpl implements TaskRepository {

    private final TaskMapper taskMapper;

    @Override
    public void save(Task task) {
        taskMapper.insert(toPO(task));
    }

    @Override
    public Task load(TaskId taskId) {
        TaskPO po = taskMapper.selectById(taskId.value());
        if (po == null) return null;
        return toDomain(po);
    }

    @Override
    public void update(Task task) {
        taskMapper.updateById(toPO(task));
    }

    @Override
    public Task getById(TaskId taskId) {
        return load(taskId);
    }

    @Override
    public void saveBurnTask(Task task) {
        save(task);
    }

    @Override
    public void updateBurnTask(Task task) {
        update(task);
    }

    private TaskPO toPO(Task task) {
        return TaskPO.builder()
                .id(task.getTaskId().value())
                .taskType(task.getTaskType().name())
                .status(task.getStatus().name())
                .step(task.getStep().name())
                .stepStatus(task.getStepStatus().name())
                .deviceId(task.getDeviceId() != null ? task.getDeviceId().value() : null)
                .discId(task.getDiscId() != null ? task.getDiscId().value() : null)
                .driveId(task.getDriveId() != null ? task.getDriveId().value() : null)
                .errorCode(task.getErrorCode())
                .errorMessage(task.getErrorReason())
                .build();
    }

    private Task toDomain(TaskPO po) {
        return Task.load(
                TaskId.of(po.getId()),
                TaskType.valueOf(po.getTaskType()),
                po.getStep() != null ? TaskStep.valueOf(po.getStep()) : null,
                po.getStepStatus() != null ? StepStatus.valueOf(po.getStepStatus()) : null,
                po.getStatus() != null ? TaskStatus.valueOf(po.getStatus()) : TaskStatus.INIT,
                po.getDeviceId() != null ? DeviceId.of(po.getDeviceId()) : null,
                po.getDiscId() != null ? DiscId.of(po.getDiscId()) : null,
                po.getDriveId() != null ? DriveId.of(po.getDriveId()) : null,
                po.getErrorCode(),
                po.getErrorMessage()
        );
    }
}
