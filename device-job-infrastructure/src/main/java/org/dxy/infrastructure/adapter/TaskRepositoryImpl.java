package org.dxy.infrastructure.adapter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.infrastructure.converter.TaskConverter;
import org.dxy.infrastructure.dao.service.TaskService;
import org.dxy.type.po.TaskPO;
import org.springframework.stereotype.Repository;

import java.util.Collection;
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
    public Task getById(TaskId taskId) {
        if (taskId == null) {
            return null;
        }
        TaskPO po = taskService.getById(taskId.value());
        return po == null ? null : taskConverter.toDomain(po);
    }

    @Override
    public List<Task> listByIds(Collection<TaskId> taskIds) {
        if (taskIds.isEmpty()) {
            return List.of();
        }
        return taskService.listByIds(taskIds.stream().map(TaskId::value).toList()).stream()
                .map(taskConverter::toDomain)
                .toList();
    }

    @Override
    public boolean existsById(TaskId taskId) {
        return taskId != null && taskService.getById(taskId.value()) != null;
    }

    @Override
    public boolean hasRunning(DeviceId deviceId) {
        LambdaQueryWrapper<TaskPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TaskPO::getDeviceId, deviceId.value()).eq(TaskPO::getStatus, "RUNNING");
        return taskService.count(wrapper) > 0;
    }

    @Override
    public boolean existsActiveByDevice(DeviceId deviceId) {
        LambdaQueryWrapper<TaskPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TaskPO::getDeviceId, deviceId.value())
                .in(TaskPO::getStatus, "RUNNING", "PENDING");
        return taskService.count(wrapper) > 0;
    }

    @Override
    public List<Task> listRunning() {
        LambdaQueryWrapper<TaskPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TaskPO::getStatus, "RUNNING").orderByAsc(TaskPO::getId);
        return taskService.list(wrapper).stream().map(taskConverter::toDomain).toList();
    }

    @Override
    public Task getOneNextPending(DeviceId deviceId) {
        LambdaQueryWrapper<TaskPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TaskPO::getDeviceId, deviceId.value()).eq(TaskPO::getStatus, "PENDING")
                .orderByAsc(TaskPO::getId);
        TaskPO po = taskService.getOne(wrapper, false);
        return po == null ? null : taskConverter.toDomain(po);
    }

    @Override
    public List<Task> listPending() {
        LambdaQueryWrapper<TaskPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TaskPO::getStatus, "PENDING").orderByAsc(TaskPO::getId);
        return taskService.list(wrapper).stream().map(taskConverter::toDomain).toList();
    }

    @Override
    public List<Task> list() {
        return taskService.list().stream().map(taskConverter::toDomain).toList();
    }

    @Override
    public long count() {
        return taskService.count();
    }

}
