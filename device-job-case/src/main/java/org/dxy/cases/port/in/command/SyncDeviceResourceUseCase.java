package org.dxy.cases.port.in.command;

import org.dxy.type.dto.device.DeviceResourceSyncRequest;
import org.dxy.type.dto.device.DeviceResourceSyncResult;

public interface SyncDeviceResourceUseCase {

    DeviceResourceSyncResult execute(DeviceResourceSyncRequest request);
}
