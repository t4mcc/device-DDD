package org.dxy.infrastructure.adapter;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.infrastructure.converter.TaskConverter;
import org.dxy.infrastructure.dao.mapper.TaskMapper;
import org.dxy.type.po.TaskPO;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * 仓储实现：任务聚合
 */
@Repository
@RequiredArgsConstructor
public class TaskRepositoryImpl implements TaskRepository {

    private final TaskMapper taskMapper;
    private final TaskConverter taskConverter;

    @Override
    public Optional<Task> getById(TaskId taskId) {
        TaskPO po = taskMapper.selectById(taskId.value());
        return po == null ? Optional.empty() : Optional.of(taskConverter.toDomain(po));
    }

    @Override
    public void save(Task task) {
        TaskPO po = taskConverter.toPO(task);
        if (taskMapper.selectById(po.getId()) == null) {
            taskMapper.insert(po);
        } else {
            taskMapper.updateById(po);
        }
    }

    @Override
    public void update(Task task) {
        taskMapper.updateById(taskConverter.toPO(task));
    }
}
