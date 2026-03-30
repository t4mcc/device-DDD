package org.dxy.domain.port;

import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.constant.RobotArmStatus;
import org.dxy.type.dto.DeviceResult;

/**
 * 机械手控制
 * 面向机械手行为
 * 取盘、放盘、搬运光盘
 */
public interface RobotArmControl {

    /**
     * 从存储区抓取指定光盘。
     *
     * @param discId 待抓取的光盘ID
     * @throws IllegalStateException 当机械手不可用或光盘不可抓取时抛出
     * @date 2026/03/19
     * @author dxy
     */
    DeviceResult pickDiscFromStorage(DiscId discId);

    /**
     * 将光盘放置到指定光驱中。
     *
     * @param discId 光盘ID
     * @param driveId 目标光驱ID
     * @throws IllegalStateException 当机械手或光驱不可用时抛出
     * @date 2026/03/19
     * @author dxy
     */
    DeviceResult placeDiscToDrive(DiscId discId, DriveId driveId);

    /**
     * 将光盘归还到存储区。
     *
     * @param discId 待归还的光盘ID
     * @throws IllegalStateException 当机械手不可用或存储区满时抛出
     * @date 2026/03/19
     * @author dxy
     */
    DeviceResult returnDiscToStorage(DiscId discId);

    /**
     * 获取机械手当前状态。
     *
     * @return 当前机械手状态 {@link RobotArmStatus}
     * @date 2026/03/19
     * @author dxy
     */
    RobotArmStatus getStatus();

    DeviceResult returnDisc(DiscId discId, DriveId driveId);
}
