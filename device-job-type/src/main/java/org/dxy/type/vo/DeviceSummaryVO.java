package org.dxy.type.vo;

import lombok.Builder;

/** 设备摘要：列表/Tab 使用，不包含光驱、机械手、盘匣与槽位。 */
@Builder
public record DeviceSummaryVO(
        Long deviceId,
        /** Tab 展示名称（当前取型号，空时回退 设备-{id}） */
        String deviceName,
        String model,
        String status,
        Boolean activated
) {
}
