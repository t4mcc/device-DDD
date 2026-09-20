package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.id.TaskId;

import java.util.Optional;

public interface TaskRepository {
    Optional<Task> getById(TaskId taskId);
    void save(Task task);
    void update(Task task);
}