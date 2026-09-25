package org.dxy.infrastructure.ws;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * WebSocket 出站报文。
 * <ul>
 *   <li>{@code snapshot}：全量设备状态（payload 为 DeviceStatusVO）</li>
 *   <li>{@code event}：离散设备运动事件（event 为事件名，payload 为事件字段）</li>
 *   <li>{@code error}：服务端错误</li>
 * </ul>
 * <p>注：全局 Jackson 把 Long 序列化为字符串（防前端精度丢失），
 * 故 deviceId/ts 在报文中是字符串，前端需 Number() 转换。</p>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record DeviceStreamMessage(
        String type,
        String event,
        Long deviceId,
        Long ts,
        Object payload,
        String message
) {

    public static DeviceStreamMessage snapshot(long deviceId, Object payload) {
        return new DeviceStreamMessage("snapshot", null, deviceId, System.currentTimeMillis(), payload, null);
    }

    public static DeviceStreamMessage event(long deviceId, String event, Object payload) {
        return new DeviceStreamMessage("event", event, deviceId, System.currentTimeMillis(), payload, null);
    }

    public static DeviceStreamMessage error(String message) {
        return new DeviceStreamMessage("error", null, null, System.currentTimeMillis(), null, message);
    }
}
