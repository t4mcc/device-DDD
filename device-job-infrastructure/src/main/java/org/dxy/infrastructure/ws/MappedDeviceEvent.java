package org.dxy.infrastructure.ws;

import java.util.Map;

/**
 * 领域事件映射结果：出线事件名 + 设备定位线索（deviceId 优先，其次 discId/driveId 反查）+ payload。
 *
 * <p>最终下发给前端的报文形如：</p>
 * <pre>{@code
 * {
 *   "type": "event",
 *   "event": "DRUM_ROTATED",
 *   "deviceId": 1,
 *   "seq": 12,
 *   "ts": 1730000000123,
 *   "payload": { "taskId": 1001, "fromColumn": 0, "toColumn": 3 }
 * }
 * }</pre>
 *
 * <p>payload 是这条事件自己的业务字段，不同事件内容不同；只放基础类型和字符串，
 * 值为 null 的字段在组装时已被剔除，前端不会收到 null 字段。</p>
 *
 * @param event    下发给前端的 WebSocket 事件名，例如 DRUM_ROTATED、DISC_PICKED
 * @param deviceId 事件直接携带的设备ID；无设备上下文的机械手/盘匣事件为 null
 * @param discId   光盘ID，deviceId 为空时用于反查所属设备
 * @param driveId  光驱ID，deviceId 为空时用于反查所属设备
 * @param payload  事件负载，例如转筒事件是 {taskId, fromColumn, toColumn}，
 *                 取盘事件是 {taskId, deviceId, discId, sourceLocation}
 */
public record MappedDeviceEvent(
        String event,
        Long deviceId,
        Long discId,
        Long driveId,
        Map<String, Object> payload
) {
}
