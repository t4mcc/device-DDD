package org.dxy.application.port;

import org.dxy.domain.model.vo.id.ProcessId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.dto.DeviceResult;

public interface DeviceExecution {

    DeviceResult moveDisc(ProcessId processId, DiscId discId, DriveId driveId);

    DeviceResult burn(ProcessId processId, DiscId discId, DriveId driveId);

    DeviceResult returnDisc(ProcessId processId, DiscId discId, DriveId driveId);
}
