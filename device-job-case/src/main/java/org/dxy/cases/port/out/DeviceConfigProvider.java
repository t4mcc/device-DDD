package org.dxy.cases.port.out;

import org.dxy.type.dto.device.DeviceConfigSnapshot;
import org.dxy.type.dto.device.DeviceConnection;

public interface DeviceConfigProvider {
    DeviceConfigSnapshot getDeviceConfig(DeviceConnection connection);
}
