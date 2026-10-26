package org.dxy.infrastructure.ws;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * WebSocket 出站报文。
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record DeviceStreamMessage(
        String type,
        String event,
        Long deviceId,
        Long seq,
        Long ts,
        Object payload,
        String message
) {

    public static DeviceStreamMessage snapshot(long deviceId, long seq, Object payload) {
        return new DeviceStreamMessage("snapshot", null, deviceId, seq, System.currentTimeMillis(), payload, null);
    }

    public static DeviceStreamMessage event(long deviceId, long seq, String event, Object payload) {
        return new DeviceStreamMessage("event", event, deviceId, seq, System.currentTimeMillis(), payload, null);
    }

    public static DeviceStreamMessage error(String message) {
        return new DeviceStreamMessage("error", null, null, null, System.currentTimeMillis(), null, message);
    }
}
