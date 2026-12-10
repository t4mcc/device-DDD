package org.dxy.cases.port.out;

import org.dxy.domain.model.vo.CarryTarget;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.DiscScanResult;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.LocationType;
import org.dxy.domain.model.vo.DeviceResult;

/**
 * 设备执行端口（领域层定义，基础设施层实现）。
 * 对应 PLC / 机械手控制器 / 光驱控制器等外部系统的硬件动作。
 * <p>机械手由设备 {@link DeviceId} 标识（一设备一机械手）。
 * 手动控制类动作（转筒/盘匣/抽片/归位/清障）为同步调用：
 * 实现方返回 {@link DeviceResult}，用例据其结果决定是否落库与推送。</p>
 */
public interface DeviceExecution {

    /**
     * 读取设备型号（PLC 内部记录的型号）。
     * <p>注册流程第一步调用；返回空表示 PLC 未返回型号或通信失败。</p>
     *
     * @param ip   PLC 通信地址
     * @param port PLC 通信端口
     * @return 设备型号；通信失败或未返回时为 {@code null}
     */
    String readDeviceModel(String ip, Integer port);

    /**
     * 转筒旋转到目标列。
     *
     * @param deviceId 设备ID
     * @param column   目标列（1 基）
     * @return 硬件执行结果
     */
    DeviceResult rotateDrum(DeviceId deviceId, Integer column);

    /**
     * 拉开盘匣。
     *
     * @param magazineId 盘匣ID
     * @return 硬件执行结果
     */
    DeviceResult openMagazine(MagazineId magazineId);

    /**
     * 关闭盘匣。
     *
     * @param magazineId 盘匣ID
     * @return 硬件执行结果
     */
    DeviceResult closeMagazine(MagazineId magazineId);

    /**
     * 初始化盘匣槽位：校准槽位并确认是否有盘。
     *
     * @param magazineId 盘匣ID
     * @param slotIndex  槽位号，从 1 开始
     * @return 硬件执行结果
     */
    DeviceResult initializeSlot(MagazineId magazineId, int slotIndex);

    /**
     * 机械手从指定物理位置抓取光盘。
     *
     * @param deviceId 设备ID
     * @param discId   光盘ID
     * @param source   源位置；从光驱取盘时可为空
     * @return 硬件执行结果
     */
    DeviceResult pickDisc(DeviceId deviceId, DiscId discId, DiscPosition source);

    /**
     * 机械手携带光盘移动到目标位置。
     *
     * @param deviceId 设备ID
     * @param target   目标位置（盘匣槽位/光驱/归位点）
     * @return 硬件执行结果
     */
    DeviceResult carryMove(DeviceId deviceId, CarryTarget target);

    /**
     * 机械手把光盘放置到目标位置。
     *
     * @param deviceId   设备ID
     * @param discId     光盘ID
     * @param targetType 目标类型：光驱或盘匣槽位
     * @param targetRef  目标引用：光驱ID或槽位索引
     * @return 硬件执行结果
     */
    DeviceResult placeDisc(DeviceId deviceId, DiscId discId, LocationType targetType, Long targetRef);

    /**
     * 弹出光驱托盘。
     *
     * @param driveId 光驱ID
     * @return 硬件执行结果
     */
    DeviceResult ejectTray(DriveId driveId);

    /**
     * 收回光驱托盘。
     *
     * @param driveId 光驱ID
     * @return 硬件执行结果
     */
    DeviceResult retractTray(DriveId driveId);

    /**
     * 机械手归位到安全原点。
     *
     * @param deviceId 设备ID
     * @return 硬件执行结果
     */
    DeviceResult homeRobotArm(DeviceId deviceId);

    /**
     * 清除机械手故障并复位。
     *
     * @param deviceId 设备ID
     * @return 硬件执行结果
     */
    DeviceResult clearRobotFault(DeviceId deviceId);

    /**
     * 清除光驱故障并复位。
     *
     * @param driveId 光驱ID
     * @return 硬件执行结果
     */
    DeviceResult clearDriveFault(DriveId driveId);

    /**
     * 启动刻录。
     *
     * @param driveId 光驱ID
     * @return 硬件执行结果
     */
    DeviceResult startBurn(DriveId driveId);

    /**
     * 带逻辑盘清单的刻录入口；未实现清单能力的适配器可沿用旧刻录行为。
     *
     * @param driveId       目标光驱ID
     * @param logicalDiscId 待刻录逻辑盘ID
     * @return 硬件执行结果
     */
    default DeviceResult startBurn(DriveId driveId, LogicalDiscId logicalDiscId) {
        return startBurn(driveId);
    }

    /**
     * 启动扫描。
     *
     * @param driveId 光驱ID
     * @return 扫描结果；包含成功标记、型号与盘面状态
     */
    DiscScanResult startScan(DriveId driveId);

    /**
     * 启动回迁读取。
     *
     * @param driveId 光驱ID
     * @return 硬件执行结果
     */
    DeviceResult startMigrate(DriveId driveId);
}
