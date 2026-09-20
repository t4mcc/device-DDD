package org.dxy.domain.port;

import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.DrivePosition;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.dto.DeviceResult;

/**
 * 设备执行端口（领域层定义，基础设施层实现）。
 *
 * <p>领域服务通过本端口驱动真实设备完成移盘/刻录/还盘动作，
 * 返回设备执行结果。使用物理位置语义，由 Device 聚合提供坐标转换。</p>
 */
public interface DeviceExecution {

    DeviceResult moveDisc(DiscPosition source, DrivePosition target, DiscId discId);

    DeviceResult returnDisc(DrivePosition source, DiscPosition target, DiscId discId);

    DeviceResult burn(DriveId driveId);

    DeviceResult scan(DriveId driveId);

    DeviceResult migrate(DriveId driveId, DiscPosition target);
}
