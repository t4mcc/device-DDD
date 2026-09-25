package org.dxy.infrastructure.ws;

import java.util.Map;

/**
 * 领域事件映射结果：出线事件名 + 设备定位线索（deviceId 优先，其次 discId/driveId 反查）+ payload。
 */
public record MappedDeviceEvent(
        String event,
        Long deviceId,
        Long discId,
        Long driveId,
        Map<String, Object> payload
) {
}
