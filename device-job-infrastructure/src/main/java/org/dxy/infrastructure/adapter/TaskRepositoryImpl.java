package org.dxy.infrastructure.adapter;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.infrastructure.converter.TaskConverter;
import org.dxy.infrastructure.dao.mapper.TaskMapper;
import org.dxy.type.po.TaskPO;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 仓储实现：任务聚合。
 */
@Repository
@RequiredArgsConstructor
public class TaskRepositoryImpl implements TaskRepository {

    private final TaskMapper taskMapper;
    private final TaskConverter taskConverter;

    @Override
    public Task getById(TaskId taskId) {
        if (taskId == null) {
            return null;
        }
        TaskPO po = taskMapper.selectById(taskId.value());
        return po == null ? null : taskConverter.toDomain(po);
    }

    @Override
    public void save(Task task) {
        TaskPO po = taskConverter.toPO(task);
        TaskPO existing = taskMapper.selectById(po.getId());
        if (existing == null) {
            taskMapper.insert(po);
        } else {
            preserveReadModelFields(po, existing);
            taskMapper.updateById(po);
        }
    }

    @Override
    public void update(Task task) {
        TaskPO po = taskConverter.toPO(task);
        TaskPO existing = taskMapper.selectById(po.getId());
        if (existing != null) {
            preserveReadModelFields(po, existing);
        }
        taskMapper.updateById(po);
    }

    private void preserveReadModelFields(TaskPO target, TaskPO existing) {
        target.setErrorCode(existing.getErrorCode());
        target.setErrorReason(existing.getErrorReason());
    }

    @Override
    public boolean hasRunning(DeviceId deviceId) {
        QueryWrapper<TaskPO> wrapper = new QueryWrapper<>();
        wrapper.eq("device_id", deviceId.value()).eq("status", "RUNNING");
        return taskMapper.selectCount(wrapper) > 0;
    }

    @Override
    public boolean existsActiveByDevice(DeviceId deviceId) {
        QueryWrapper<TaskPO> wrapper = new QueryWrapper<>();
        wrapper.eq("device_id", deviceId.value())
                .in("status", "RUNNING", "PENDING");
        return taskMapper.selectCount(wrapper) > 0;
    }

    @Override
    public List<Task> listRunning() {
        QueryWrapper<TaskPO> wrapper = new QueryWrapper<>();
        wrapper.eq("status", "RUNNING").orderByAsc("id");
        return taskMapper.selectList(wrapper).stream().map(taskConverter::toDomain).toList();
    }

    @Override
    public Task getOneNextPending(DeviceId deviceId) {
        QueryWrapper<TaskPO> wrapper = new QueryWrapper<>();
        wrapper.eq("device_id", deviceId.value()).eq("status", "PENDING")
                .orderByAsc("id").last("limit 1");
        TaskPO po = taskMapper.selectOne(wrapper);
        return po == null ? null : taskConverter.toDomain(po);
    }

    @Override
    public List<Task> listPending() {
        QueryWrapper<TaskPO> wrapper = new QueryWrapper<>();
        wrapper.eq("status", "PENDING").orderByAsc("id");
        return taskMapper.selectList(wrapper).stream().map(taskConverter::toDomain).toList();
    }
}
