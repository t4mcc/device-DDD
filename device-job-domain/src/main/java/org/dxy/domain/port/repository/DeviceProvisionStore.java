package org.dxy.domain.port.repository;

import org.dxy.domain.model.vo.id.DeviceId;

import org.dxy.domain.model.DeviceComposition;

/**
 * 设备建档存储端口：只负责把领域计划持久化，不决定资源结构。
 */
public interface DeviceProvisionStore {

    /** @param deviceName 应用层输入的名称，仅用于写 device.device_name */
    void save(DeviceComposition plan, String deviceName);

    /** 该设备是否已经有盘匣/光盘资源（用于应用层判断是否重复播种）。 */
    boolean hasResources(DeviceId deviceId);
}
