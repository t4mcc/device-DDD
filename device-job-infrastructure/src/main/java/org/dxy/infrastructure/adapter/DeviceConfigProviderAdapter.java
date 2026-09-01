package org.dxy.infrastructure.adapter;

import lombok.RequiredArgsConstructor;
import org.dxy.application.port.out.DeviceConfigProvider;
import org.dxy.infrastructure.device.DeviceOperator;
import org.dxy.type.dto.device.DeviceConfigSnapshot;
import org.dxy.type.dto.device.DeviceConnection;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DeviceConfigProviderAdapter implements DeviceConfigProvider {

    private final DeviceOperator deviceOperator;

    @Override
    public DeviceConfigSnapshot getDeviceConfig(DeviceConnection connection) {
        return deviceOperator.getDeviceConfig(connection);
    }
}
