package org.dxy.domain.port;

import org.dxy.domain.model.vo.id.BurnId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.dto.DeviceResult;

/**
 * 设备执行端口（领域层定义，基础设施层实现）。
 *
 * <p>领域服务通过本端口驱动真实设备完成移盘/刻录/还盘动作，
 * 返回设备执行结果。</p>
 */
public interface DeviceExecution {

    DeviceResult moveDisc(BurnId burnId, DiscId discId, DriveId driveId);

    DeviceResult burn(BurnId burnId, DiscId discId, DriveId driveId);

    DeviceResult returnDisc(BurnId burnId, DiscId discId, DriveId driveId);
}
