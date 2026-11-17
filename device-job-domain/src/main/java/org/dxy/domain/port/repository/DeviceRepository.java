package org.dxy.domain.port.repository;

import org.dxy.domain.model.DeviceComposition;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.vo.id.DeviceId;

public interface DeviceRepository extends BaseRepository<Device, DeviceId> {

    /** 一次性保存设备及其光驱、盘匣和光盘资源。 */
    void save(DeviceComposition composition, String deviceName);

    /** 设备是否已经存在盘匣或光盘资源。 */
    boolean hasResources(DeviceId deviceId);

    /** 在同一事务内删除设备及其设备级资源，历史任务保留。 */
    void removeById(DeviceId deviceId);
}
