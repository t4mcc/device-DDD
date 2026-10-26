package org.dxy.infrastructure.ws;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.type.vo.DeviceStatusVO;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 报文发送器：统一序列化、有界排队与发送。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DeviceStreamSender {

    private static final int MAX_QUEUE_SIZE = 256;

    private final ObjectMapper objectMapper;
    private final DeviceSubscriptionRegistry registry;
    private final Map<String, SessionQueue> queues = new ConcurrentHashMap<>();

    public void sendSnapshot(WebSocketSession session, long deviceId, long seq, DeviceStatusVO status) {
        sendToSession(session, DeviceStreamMessage.snapshot(deviceId, seq, status), true);
    }

    public void sendError(WebSocketSession session, String message) {
        sendToSession(session, DeviceStreamMessage.error(message), false);
    }

    public void broadcastSnapshot(long deviceId, long seq, DeviceStatusVO status) {
        String json = serialize(DeviceStreamMessage.snapshot(deviceId, seq, status));
        if (json != null) {
            broadcast(deviceId, json, true);
        }
    }

    public void broadcastEvent(long deviceId, long seq, MappedDeviceEvent mapped) {
        String json = serialize(DeviceStreamMessage.event(deviceId, seq, mapped.event(), mapped.payload()));
        if (json != null) {
            broadcast(deviceId, json, false);
        }
    }

    public void clearSession(WebSocketSession session) {
        queues.remove(session.getId());
    }

    private void broadcast(long deviceId, String json, boolean snapshot) {
        List<WebSocketSession> sessions = registry.subscribersOf(deviceId);
        for (WebSocketSession session : sessions) {
            enqueue(session, json, snapshot);
        }
    }

    private void sendToSession(WebSocketSession session, DeviceStreamMessage message, boolean snapshot) {
        String json = serialize(message);
        if (json != null) {
            enqueue(registry.decorated(session), json, snapshot);
        }
    }

    private void enqueue(WebSocketSession session, String json, boolean snapshot) {
        SessionQueue queue = queues.computeIfAbsent(session.getId(), id -> new SessionQueue());
        queue.offer(session, json, snapshot);
    }

    private String serialize(DeviceStreamMessage message) {
        try {
            return objectMapper.writeValueAsString(message);
        } catch (Exception e) {
            log.error("[WS] 报文序列化失败 | type={}", message.type(), e);
            return null;
        }
    }

    private void onSendFailure(WebSocketSession session, Exception e) {
        log.warn("[WS] 发送失败，清理会话 | sessionId={}, err={}", session.getId(), e.getMessage());
        queues.remove(session.getId());
        try {
            if (session.isOpen()) {
                session.close();
            }
        } catch (Exception ignored) {
            log.debug("[WS] 关闭失败会话异常 | sessionId={}", session.getId());
        }
        registry.remove(session);
    }

    private final class SessionQueue {

        private final Deque<Outbound> messages = new ArrayDeque<>();
        private boolean draining;

        void offer(WebSocketSession session, String json, boolean snapshot) {
            synchronized (this) {
                if (snapshot) {
                    messages.clear();
                }
                while (messages.size() >= MAX_QUEUE_SIZE) {
                    messages.removeFirst();
                }
                messages.addLast(new Outbound(json));
                if (draining) {
                    return;
                }
                draining = true;
            }
            drain(session);
        }

        private void drain(WebSocketSession session) {
            while (true) {
                Outbound message;
                synchronized (this) {
                    message = messages.pollFirst();
                    if (message == null) {
                        draining = false;
                        if (messages.isEmpty()) {
                            queues.remove(session.getId(), this);
                        }
                        return;
                    }
                }
                try {
                    session.sendMessage(new TextMessage(message.json()));
                } catch (Exception e) {
                    synchronized (this) {
                        messages.clear();
                        draining = false;
                    }
                    onSendFailure(session, e);
                    return;
                }
            }
        }
    }

    private record Outbound(String json) {
    }
}
