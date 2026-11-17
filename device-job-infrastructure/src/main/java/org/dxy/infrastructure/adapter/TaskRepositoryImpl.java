package org.dxy.infrastructure.adapter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.TaskStatus;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.infrastructure.converter.TaskConverter;
import org.dxy.infrastructure.dao.service.TaskService;
import org.dxy.type.po.TaskPO;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 仓储实现：任务聚合。
 */
@Repository
@RequiredArgsConstructor
public class TaskRepositoryImpl
        extends AbstractRepository<Task, TaskId, TaskPO, TaskService>
        implements TaskRepository {

    private final TaskService taskService;
    private final TaskConverter taskConverter;

    @Override
    protected TaskService service() { return taskService; }

    @Override
    protected TaskPO toPO(Task task) { return taskConverter.toPO(task); }

    @Override
    protected Task toDomain(TaskPO po) { return taskConverter.toDomain(po); }

    @Override
    protected Long toDatabaseId(TaskId taskId) { return taskId.value(); }

    @Override
    public boolean hasRunning(DeviceId deviceId) {
        LambdaQueryWrapper<TaskPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TaskPO::getDeviceId, deviceId.value())
                .eq(TaskPO::getStatus, TaskStatus.RUNNING.name());
        return taskService.count(wrapper) > 0;
    }

    @Override
    public boolean existsActiveByDevice(DeviceId deviceId) {
        LambdaQueryWrapper<TaskPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TaskPO::getDeviceId, deviceId.value())
                .in(TaskPO::getStatus, TaskStatus.RUNNING.name(), TaskStatus.PENDING.name());
        return taskService.count(wrapper) > 0;
    }

    @Override
    public List<Task> listRunning() {
        LambdaQueryWrapper<TaskPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TaskPO::getStatus, TaskStatus.RUNNING.name()).orderByAsc(TaskPO::getId);
        return taskService.list(wrapper).stream().map(taskConverter::toDomain).toList();
    }

    @Override
    public Task getOneNextPending(DeviceId deviceId) {
        LambdaQueryWrapper<TaskPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TaskPO::getDeviceId, deviceId.value()).eq(TaskPO::getStatus, TaskStatus.PENDING.name())
                .orderByAsc(TaskPO::getId);
        TaskPO po = taskService.getOne(wrapper, false);
        return po == null ? null : taskConverter.toDomain(po);
    }

    @Override
    public List<Task> listPending() {
        LambdaQueryWrapper<TaskPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TaskPO::getStatus, TaskStatus.PENDING.name()).orderByAsc(TaskPO::getId);
        return taskService.list(wrapper).stream().map(taskConverter::toDomain).toList();
    }

}
