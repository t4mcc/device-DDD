package org.dxy.infrastructure.ws;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.infrastructure.service.DeviceStatusQueryService;
import org.dxy.type.vo.DeviceStatusVO;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.PongMessage;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

/**
 * 设备实时通道处理器（/ws/devices）。
 * <p>入站报文：{@code {"action":"subscribe","deviceId":1}} / {@code {"action":"unsubscribe","deviceId":1}}；
 * 订阅成功立即回推 {@code snapshot}，设备不存在回 {@code error}。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DeviceWebSocketHandler extends TextWebSocketHandler {

    private final ObjectMapper objectMapper;
    private final DeviceSubscriptionRegistry registry;
    private final DeviceStreamSender sender;
    private final DeviceStatusQueryService queryService;
    private final DeviceStreamSequence sequence;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        registry.register(session);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        registry.touch(session);
        String action;
        JsonNode node;
        try {
            node = objectMapper.readTree(message.getPayload());
            action = node.path("action").asText("");
        } catch (Exception e) {
            log.warn("[WS] 报文解析失败 | sessionId={}, payload={}", session.getId(), message.getPayload());
            sender.sendError(session, "报文格式错误，应为 {\"action\":\"subscribe|unsubscribe\",\"deviceId\":1}");
            return;
        }

        switch (action) {
            case "subscribe" -> handleSubscribe(session, node.path("deviceId").asLong());
            case "unsubscribe" -> registry.unsubscribe(session, node.path("deviceId").asLong());
            case "resync" -> handleResync(session, node.path("deviceId").asLong());
            default -> sender.sendError(session, "未知指令: " + action);
        }
    }

    private void handleSubscribe(WebSocketSession session, long deviceId) {
        DeviceStatusVO status = queryService.getStatus(deviceId);
        if (status == null) {
            log.info("[WS] 订阅失败，设备不存在 | sessionId={}, deviceId={}", session.getId(), deviceId);
            sender.sendError(session, "设备不存在: " + deviceId);
            return;
        }
        registry.subscribe(session, deviceId);
        sender.sendSnapshot(session, deviceId, sequence.current(deviceId), status);
    }

    private void handleResync(WebSocketSession session, long deviceId) {
        if (!registry.isSubscribed(session, deviceId)) {
            sender.sendError(session, "未订阅设备: " + deviceId);
            return;
        }
        DeviceStatusVO status = queryService.getStatus(deviceId);
        if (status == null) {
            sender.sendError(session, "设备不存在: " + deviceId);
            return;
        }
        sender.sendSnapshot(session, deviceId, sequence.current(deviceId), status);
    }

    @Override
    protected void handlePongMessage(WebSocketSession session, PongMessage message) {
        registry.touch(session);
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        log.warn("[WS] 传输异常 | sessionId={}, err={}", session.getId(), exception.getMessage());
        sender.clearSession(session);
        registry.remove(session);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        sender.clearSession(session);
        registry.remove(session);
    }
}
