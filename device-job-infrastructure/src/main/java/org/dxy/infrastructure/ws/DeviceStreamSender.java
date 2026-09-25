package org.dxy.infrastructure.ws;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.type.vo.DeviceStatusVO;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.util.List;

/**
 * 报文发送器：统一序列化与发送，发送失败即清理会话。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DeviceStreamSender {

    private final ObjectMapper objectMapper;
    private final DeviceSubscriptionRegistry registry;

    /** 单会话发送快照 */
    public void sendSnapshot(WebSocketSession session, long deviceId, DeviceStatusVO status) {
        sendToSession(session, DeviceStreamMessage.snapshot(deviceId, status));
    }

    /** 单会话发送错误 */
    public void sendError(WebSocketSession session, String message) {
        sendToSession(session, DeviceStreamMessage.error(message));
    }

    /** 广播快照给某设备订阅者 */
    public void broadcastSnapshot(long deviceId, DeviceStatusVO status) {
        String json = serialize(DeviceStreamMessage.snapshot(deviceId, status));
        if (json != null) {
            broadcast(deviceId, json);
        }
    }

    /** 广播事件给某设备订阅者 */
    public void broadcastEvent(long deviceId, MappedDeviceEvent mapped) {
        String json = serialize(DeviceStreamMessage.event(deviceId, mapped.event(), mapped.payload()));
        if (json != null) {
            broadcast(deviceId, json);
        }
    }

    private void broadcast(long deviceId, String json) {
        List<WebSocketSession> sessions = registry.subscribersOf(deviceId);
        for (WebSocketSession session : sessions) {
            sendRaw(session, json);
        }
    }

    private void sendToSession(WebSocketSession session, DeviceStreamMessage message) {
        String json = serialize(message);
        if (json != null) {
            sendRaw(registry.decorated(session), json);
        }
    }

    private void sendRaw(WebSocketSession session, String json) {
        try {
            session.sendMessage(new TextMessage(json));
        } catch (Exception e) {
            log.warn("[WS] 发送失败，清理会话 | sessionId={}, err={}", session.getId(), e.getMessage());
            try {
                if (session.isOpen()) {
                    session.close();
                }
            } catch (Exception ignored) {
                log.debug("[WS] 关闭失败会话异常 | sessionId={}", session.getId());
            }
            registry.remove(session);
        }
    }

    private String serialize(DeviceStreamMessage message) {
        try {
            return objectMapper.writeValueAsString(message);
        } catch (Exception e) {
            log.error("[WS] 报文序列化失败 | type={}", message.type(), e);
            return null;
        }
    }
}
