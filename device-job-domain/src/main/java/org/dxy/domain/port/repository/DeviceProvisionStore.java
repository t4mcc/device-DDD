package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.DeviceComposition;

/**
 * 设备建档存储端口：只负责把领域计划持久化，不决定资源结构。
 */
public interface DeviceProvisionStore {

    void save(DeviceComposition plan);

    /** 该设备是否已经有盘匣/光盘资源（用于应用层判断是否重复播种）。 */
    boolean hasResources(long deviceId);
}
