package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.TaskId;

import java.util.List;
import java.util.Optional;

public interface TaskRepository {
    Optional<Task> getById(TaskId taskId);
    Optional<Task> findByRequestId(String requestId);
    void save(Task task);
    void update(Task task);

    boolean hasRunning(DeviceId deviceId);

    /** 设备是否存在 RUNNING/PENDING 任务（删除设备前校验）。 */
    boolean existsActiveByDevice(DeviceId deviceId);

    List<Task> findRunning();

    Optional<Task> findNextPending(DeviceId deviceId);

    List<Task> findPending();
}