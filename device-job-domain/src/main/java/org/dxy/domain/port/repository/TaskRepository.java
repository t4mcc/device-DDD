package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.TaskId;

import java.util.List;

public interface TaskRepository extends BaseRepository<Task, TaskId> {

    boolean hasRunning(DeviceId deviceId);

    /** 设备是否存在 RUNNING/PENDING 任务（删除设备前校验）。 */
    boolean existsActiveByDevice(DeviceId deviceId);

    List<Task> listRunning();

    Task getOneNextPending(DeviceId deviceId);

    List<Task> listPending();
}
