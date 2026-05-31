package org.dxy.application.port;

import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.constant.TaskType;

public interface DeviceExecution {

    void moveDisc(TaskId taskId, TaskType taskType, DiscId discId, DriveId driveId);

    void burn(TaskId taskId, TaskType taskType, DiscId discId, DriveId driveId);

    void returnDisc(TaskId taskId, TaskType taskType, DiscId discId, DriveId driveId);
}
