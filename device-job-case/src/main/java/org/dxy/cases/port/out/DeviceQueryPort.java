package org.dxy.cases.port.out;

import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.type.vo.device.DeviceDetailVO;
import org.dxy.type.vo.device.DeviceSlotVO;
import org.dxy.type.vo.device.DeviceSummaryVO;

import java.util.List;
import java.util.Optional;

/**
 * 设备查询端口：读取设备摘要、设备详情与盘匣槽位。
 */
public interface DeviceQueryPort {

    /**
     * 查询全部设备摘要。
     *
     * @return 设备摘要列表
     */
    List<DeviceSummaryVO> listDevices();

    /**
     * 查询设备详情。
     *
     * @param deviceId 设备标识
     * @return 设备详情；设备不存在时返回空
     */
    Optional<DeviceDetailVO> getDeviceDetail(DeviceId deviceId);

    /**
     * 查询盘匣槽位。
     *
     * @param magazineId 盘匣标识
     * @return 槽位列表；盘匣不存在时返回空
     */
    Optional<List<DeviceSlotVO>> listMagazineSlots(long magazineId);
}
