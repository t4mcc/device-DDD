package org.dxy.domain.port.repository;

import org.dxy.domain.model.DeviceComposition;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.vo.id.DeviceId;

import java.util.Collection;

public interface DeviceRepository extends BaseRepository<Device, DeviceId> {

    /** 设备建档：一次性保存设备及其光驱、盘匣和光盘资源。 */
    boolean provision(DeviceComposition composition, String deviceName);

    /** 设备是否已经存在盘匣或光盘资源。 */
    boolean hasResources(DeviceId deviceId);

    /** 注销设备并清理其告警、光盘、盘匣和光驱资源。 */
    boolean decommission(DeviceId deviceId);

    /** 批量注销设备并清理其关联资源。 */
    boolean decommissionBatch(Collection<DeviceId> deviceIds);

}
