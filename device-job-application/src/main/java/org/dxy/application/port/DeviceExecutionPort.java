package org.dxy.application.port;

import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

public interface DeviceExecutionPort {

    void moveDisc(TaskId taskId, DiscId discId, DriveId driveId);

    void burn(TaskId taskId, DiscId discId, DriveId driveId);

    void returnDisc(TaskId taskId, DiscId discId, DriveId driveId);
}
