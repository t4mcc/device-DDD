package org.dxy.type.vo;

import lombok.Builder;

/** 光驱状态视图 */
@Builder
public record DriveStatusVO(
        /** 设备ID */
        Long deviceId,
        /** 光驱ID */
        Long driveId,
        /** 光驱状态：IDLE / BUSY / FAULT */
        String status,
        /** 当前盘片ID（null = 无盘） */
        Long currentDiscId,
        /** 抽片状态：EJECTED / RETRACTED */
        String trayState,
        /** 抽片是否已弹出（后端判定，前端直接据此执行托盘动作） */
        Boolean trayOpen
) {
}
