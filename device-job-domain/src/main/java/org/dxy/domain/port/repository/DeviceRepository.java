package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.vo.id.DeviceId;

public interface DeviceRepository {

    Device load(DeviceId deviceId);

    void save(Device device);
}
