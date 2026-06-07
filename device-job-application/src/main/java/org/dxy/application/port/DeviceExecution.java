package org.dxy.application.port;

import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.constant.TaskType;
import org.dxy.type.dto.DeviceResult;

public interface DeviceExecution {

    DeviceResult moveDisc(TaskId taskId, TaskType taskType, DiscId discId, DriveId driveId);

    DeviceResult burn(TaskId taskId, TaskType taskType, DiscId discId, DriveId driveId);

    DeviceResult returnDisc(TaskId taskId, TaskType taskType, DiscId discId, DriveId driveId);
}
