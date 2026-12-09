package org.dxy.type.vo.device;

import lombok.Builder;

/**
 * 光驱节点。
 *
 * @param driveId       光驱标识
 * @param status        运行状态
 * @param trayState     托盘状态
 * @param trayOpen      托盘是否已弹出
 * @param currentDiscId 当前光盘标识；无盘时为空
 */
@Builder
public record DeviceDriveVO(
        Long driveId,
        String status,
        String trayState,
        Boolean trayOpen,
        Long currentDiscId
) {
}
