package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.vo.DeviceModel;

/**
 * 设备建档端口：按 PLC 上报的型号建立设备全部档案。
 * <p>用例只把型号交给基础设施层；型号 → 默认配置（列/层/盘匣/槽位/光驱数）
 * 以及各表持久化（device / robot_arm / drive / magazine / disc 及台账视图）
 * 全部由实现按型号决定。</p>
 */
public interface DeviceProvisionPort {

    /**
     * 建立设备档案（同一事务）。
     *
     * @param deviceId 设备ID
     * @param ip       设备 IP
     * @param port     设备端口
     * @param model    PLC 上报的型号（已解析为枚举）
     * @return 设备聚合（含待发布事件，由用例统一发布）
     */
    Device provision(long deviceId, String ip, Integer port, DeviceModel model);
}
