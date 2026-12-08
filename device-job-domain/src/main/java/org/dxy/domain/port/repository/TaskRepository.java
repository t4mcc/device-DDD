package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.id.TaskId;

import java.util.List;

public interface TaskRepository extends BaseRepository<Task, TaskId> {

    List<Task> listRunning();

    List<Task> listPending();
}
