package org.dxy.domain.port.repository;

import org.dxy.domain.model.vo.id.DeviceId;

/**
 * 设备生命周期端口：删除设备及其设备级资源（同一事务）。
 */
public interface DeviceLifecyclePort {

    void delete(DeviceId deviceId);
}
