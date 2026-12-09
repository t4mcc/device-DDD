package org.dxy.cases.port.in;

import org.dxy.type.dto.CommonDto;
import org.dxy.type.vo.device.DeviceDetailVO;
import org.dxy.type.vo.device.DeviceSlotVO;
import org.dxy.type.vo.device.DeviceSummaryVO;

import java.util.List;

/**
 * 设备查询用例：设备列表、设备详情与盘匣槽位。
 */
public interface QueryDeviceUseCase {

    /**
     * 查询设备列表。
     *
     * @return 设备列表；没有设备时返回成功与空列表
     */
    CommonDto<List<DeviceSummaryVO>> listDevices();

    /**
     * 查询设备详情。
     *
     * @param deviceId 设备标识
     * @return 设备详情；设备不存在时返回失败提示
     */
    CommonDto<DeviceDetailVO> getDeviceDetail(long deviceId);

    /**
     * 按盘匣标识查询槽位。
     *
     * @param magazineId 盘匣标识
     * @return 槽位列表；盘匣不存在或标识非法时返回失败提示
     */
    CommonDto<List<DeviceSlotVO>> listMagazineSlots(String magazineId);
}
