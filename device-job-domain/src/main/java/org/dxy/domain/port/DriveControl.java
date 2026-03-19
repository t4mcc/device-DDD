package org.dxy.domain.port;

import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.constant.DriveStatus;
import org.dxy.type.dto.DeviceResult;

/**
 * 光驱控制
 * 面向光驱行为
 * 只做光盘相关操作
 */
public interface DriveControl {

    /**
     * 光驱检测光盘已就位并准备开始刻录。
     *
     * @param driveId 光驱ID
     * @return {@link DeviceResult} 包含操作是否成功及错误信息
     */
    DeviceResult loadDisc(DriveId driveId);

    /**
     * 启动光盘刻录。
     *
     * @param driveId 光驱ID
     * @return {@link DeviceResult} 包含操作是否成功及错误信息
     */
    DeviceResult startBurn(DriveId driveId);


    /**
     * 卸载光盘。
     *
     * @param driveId 光驱ID
     * @return {@link DeviceResult} 包含操作是否成功及错误信息
     */
    DeviceResult unloadDisc(DriveId driveId);

    /**
     * 获取光驱当前状态。
     *
     * @param driveId 光驱ID
     * @return {@link DriveStatus} 光驱状态枚举
     */
    DriveStatus getStatus(DriveId driveId);
}
