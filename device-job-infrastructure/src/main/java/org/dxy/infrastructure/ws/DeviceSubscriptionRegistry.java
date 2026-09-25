package org.dxy.infrastructure.ws;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.PingMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * WebSocket 会话与订阅注册表（内存，单实例）。
 * <p>双向索引：会话 → 订阅的 deviceId 集合、deviceId → 会话集合，保证按设备隔离推送。
 * 会话统一用 {@link ConcurrentWebSocketSessionDecorator} 包装（串行化发送 + 发送缓冲/超时上限）。
 * 内置心跳：定期 ping，空闲超时或发送失败即关闭并清理会话。</p>
 */
@Slf4j
@Component
public class DeviceSubscriptionRegistry {

    private static final int SEND_TIME_LIMIT_MS = 10_000;
    private static final int SEND_BUFFER_LIMIT_BYTES = 512 * 1024;
    private static final long HEARTBEAT_INTERVAL_MS = 30_000;
    private static final long IDLE_TIMEOUT_MS = 90_000;

    /** sessionId → 会话状态 */
    private final Map<String, SessionState> sessions = new ConcurrentHashMap<>();
    /** deviceId → sessionId 集合 */
    private final Map<Long, Set<String>> deviceIndex = new ConcurrentHashMap<>();
    private final ScheduledExecutorService heartbeatScheduler =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "device-ws-heartbeat");
                t.setDaemon(true);
                return t;
            });

    @PostConstruct
    void startHeartbeat() {
        heartbeatScheduler.scheduleAtFixedRate(this::heartbeat,
                HEARTBEAT_INTERVAL_MS, HEARTBEAT_INTERVAL_MS, TimeUnit.MILLISECONDS);
    }

    @PreDestroy
    void shutdown() {
        heartbeatScheduler.shutdownNow();
        sessions.values().forEach(s -> closeQuietly(s.session));
        sessions.clear();
        deviceIndex.clear();
    }

    /** 连接建立：注册会话（包装装饰器） */
    public WebSocketSession register(WebSocketSession raw) {
        WebSocketSession decorated = new ConcurrentWebSocketSessionDecorator(
                raw, SEND_TIME_LIMIT_MS, SEND_BUFFER_LIMIT_BYTES);
        sessions.put(raw.getId(), new SessionState(decorated));
        log.info("[WS] 会话注册 | sessionId={}, 在线会话={}", raw.getId(), sessions.size());
        return decorated;
    }

    /** 订阅设备 */
    public void subscribe(WebSocketSession session, long deviceId) {
        SessionState state = sessions.get(session.getId());
        if (state == null) {
            return;
        }
        state.deviceIds.add(deviceId);
        deviceIndex.computeIfAbsent(deviceId, k -> ConcurrentHashMap.newKeySet()).add(session.getId());
        log.info("[WS] 订阅 | sessionId={}, deviceId={}", session.getId(), deviceId);
    }

    /** 取消订阅 */
    public void unsubscribe(WebSocketSession session, long deviceId) {
        SessionState state = sessions.get(session.getId());
        if (state != null) {
            state.deviceIds.remove(deviceId);
        }
        Set<String> ids = deviceIndex.get(deviceId);
        if (ids != null) {
            ids.remove(session.getId());
            if (ids.isEmpty()) {
                deviceIndex.remove(deviceId);
            }
        }
        log.info("[WS] 取消订阅 | sessionId={}, deviceId={}", session.getId(), deviceId);
    }

    /** 会话关闭/异常：清理会话与全部订阅 */
    public void remove(WebSocketSession session) {
        SessionState state = sessions.remove(session.getId());
        if (state == null) {
            return;
        }
        state.deviceIds.forEach(deviceId -> {
            Set<String> ids = deviceIndex.get(deviceId);
            if (ids != null) {
                ids.remove(session.getId());
                if (ids.isEmpty()) {
                    deviceIndex.remove(deviceId);
                }
            }
        });
        log.info("[WS] 会话移除 | sessionId={}, 在线会话={}", session.getId(), sessions.size());
    }

    /** 刷新会话活跃时间（收到任何入站报文/心跳应答时调用） */
    public void touch(WebSocketSession session) {
        SessionState state = sessions.get(session.getId());
        if (state != null) {
            state.lastActivity.set(System.currentTimeMillis());
        }
    }

    /** 某设备的订阅会话（已用装饰器包装，可直接发送） */
    public List<WebSocketSession> subscribersOf(long deviceId) {
        Set<String> ids = deviceIndex.get(deviceId);
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        List<WebSocketSession> result = new ArrayList<>(ids.size());
        for (String id : ids) {
            SessionState state = sessions.get(id);
            if (state != null) {
                result.add(state.session);
            }
        }
        return result;
    }

    /** 当前已订阅的 deviceId 集合（事件无法解析设备时的回退广播目标） */
    public Set<Long> subscribedDeviceIds() {
        return Set.copyOf(deviceIndex.keySet());
    }

    /** 取会话的装饰器包装（不存在时返回原会话），保证发送串行化 */
    public WebSocketSession decorated(WebSocketSession session) {
        SessionState state = sessions.get(session.getId());
        return state != null ? state.session : session;
    }

    public boolean isSubscribed(WebSocketSession session, long deviceId) {
        SessionState state = sessions.get(session.getId());
        return state != null && state.deviceIds.contains(deviceId);
    }

    private void heartbeat() {
        long now = System.currentTimeMillis();
        sessions.values().forEach(state -> {
            String sessionId = state.session.getId();
            if (now - state.lastActivity.get() > IDLE_TIMEOUT_MS) {
                log.warn("[WS] 会话空闲超时，关闭 | sessionId={}", sessionId);
                closeQuietly(state.session);
                remove(state.session);
                return;
            }
            try {
                state.session.sendMessage(new PingMessage());
            } catch (Exception e) {
                log.warn("[WS] 心跳发送失败，清理会话 | sessionId={}, err={}", sessionId, e.getMessage());
                closeQuietly(state.session);
                remove(state.session);
            }
        });
    }

    private void closeQuietly(WebSocketSession session) {
        try {
            if (session.isOpen()) {
                session.close(CloseStatus.NORMAL);
            }
        } catch (IOException e) {
            log.debug("[WS] 关闭会话异常 | sessionId={}, err={}", session.getId(), e.getMessage());
        }
    }

    private static final class SessionState {
        private final WebSocketSession session;
        private final Set<Long> deviceIds = ConcurrentHashMap.newKeySet();
        private final AtomicLong lastActivity = new AtomicLong(System.currentTimeMillis());

        private SessionState(WebSocketSession session) {
            this.session = session;
        }
    }
}
