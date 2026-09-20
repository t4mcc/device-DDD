package org.dxy.infrastructure.adapter;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.infrastructure.converter.TaskConverter;
import org.dxy.type.po.TaskPO;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
@RequiredArgsConstructor
public class TaskRepositoryImpl implements TaskRepository {

    private final org.dxy.infrastructure.dao.mapper.TaskMapper taskMapper;
    private final TaskConverter converter;

    @Override
    public java.util.Optional<Task> getById(TaskId taskId) {
        TaskPO po = taskMapper.selectById(taskId.value());
        if (po == null) return java.util.Optional.empty();
        return java.util.Optional.ofNullable(converter.toDomain(po));
    }

    @Override
    public void save(Task task) {
        TaskPO po = converter.toPO(task);
        po.setCreateTime(LocalDateTime.now());
        po.setUpdateTime(LocalDateTime.now());
        taskMapper.insert(po);
    }

    @Override
    public void update(Task task) {
        TaskPO po = converter.toPO(task);
        po.setUpdateTime(LocalDateTime.now());
        taskMapper.updateById(po);
    }
}