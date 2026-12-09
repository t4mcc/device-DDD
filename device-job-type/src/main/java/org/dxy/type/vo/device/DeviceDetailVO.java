package org.dxy.type.vo.device;

import lombok.Builder;

import java.util.List;

/**
 * 设备详情：按物理结构组织的列 → 层 → 盘匣，以及光驱、机械手。
 *
 * @param deviceId     设备标识
 * @param deviceName   设备名称
 * @param deviceModel  设备型号
 * @param deviceIp     设备 IP
 * @param devicePort   设备端口
 * @param active       是否已激活
 * @param status       连接状态
 * @param topology     型号拓扑参数
 * @param drumStatus   转筒运行状态
 * @param currentColumn 当前对准机械手的列
 * @param magazineCount 盘匣总数
 * @param discCount    设备内光盘总数
 * @param columns      列层级
 * @param drives       光驱
 * @param robot        机械手
 */
@Builder
public record DeviceDetailVO(
        Long deviceId,
        String deviceName,
        String deviceModel,
        String deviceIp,
        Integer devicePort,
        Boolean active,
        String status,
        DeviceTopologyVO topology,
        String drumStatus,
        Integer currentColumn,
        Integer magazineCount,
        Integer discCount,
        List<DeviceColumnVO> columns,
        List<DeviceDriveVO> drives,
        DeviceRobotVO robot
) {
}
