package org.dxy.type.vo.device;

import lombok.Builder;

/**
 * 设备列表项：用于设备页签，只包含标识、名称、型号与连接状态。
 *
 * @param deviceId    设备标识
 * @param deviceName  设备名称
 * @param deviceModel 设备型号
 * @param status      连接状态
 * @param active      是否已激活
 */
@Builder
public record DeviceSummaryVO(
        Long deviceId,
        String deviceName,
        String deviceModel,
        String status,
        Boolean active
) {
}
