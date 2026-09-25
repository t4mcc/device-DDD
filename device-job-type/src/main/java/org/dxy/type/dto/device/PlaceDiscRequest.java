package org.dxy.type.dto.device;

/** 机械手放盘请求：DRIVE=交盘到光驱（driveId 必填）；SLOT=按原位归还盘匣 */
public record PlaceDiscRequest(
        /** 设备ID */
        Long deviceId,
        /** 机械手ID */
        Long robotId,
        /** 目标类型：DRIVE / SLOT */
        String targetType,
        /** 目标光驱ID（targetType=DRIVE 时必填） */
        Long driveId
) {
}
