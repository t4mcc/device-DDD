package org.dxy.infrastructure.adapter;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.infrastructure.converter.TaskConverter;
import org.dxy.infrastructure.dao.mapper.TaskMapper;
import org.dxy.type.po.TaskPO;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class TaskRepositoryImpl implements TaskRepository {

    private final TaskMapper taskMapper;
    private final TaskConverter taskConverter;

    @Override
    public void save(Task task) {
        taskMapper.insert(taskConverter.toPO(task));
    }

    @Override
    public Task load(TaskId taskId) {
        TaskPO po = taskMapper.selectById(taskId.value());
        if (po == null) return null;
        return taskConverter.toDomain(po);
    }

    @Override
    public void update(Task task) {
        taskMapper.updateById(taskConverter.toPO(task));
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
}
