package org.dxy.app;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 设备实时通道集成测试（需要 MySQL 与可用端口）。
 * <p>默认跳过，设置环境变量 {@code DEVICE_WS_IT=true} 后运行：
 * 注册设备 → 连接 /ws/devices → 订阅收到 snapshot → 下发旋转命令 → 收到 DRUM_ROTATED 事件。</p>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@EnabledIfEnvironmentVariable(named = "DEVICE_WS_IT", matches = "true")
class DeviceWebSocketIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void 订阅收到快照且旋转命令推送事件() throws Exception {
        // 1. 注册设备（幂等：重复注册只刷新聚合）
        postJson("/api/devices/register", "{\"deviceId\":1,\"ip\":\"127.0.0.1\",\"port\":9000}");

        // 2. 连接实时通道
        BlockingQueue<String> messages = new LinkedBlockingQueue<>();
        WebSocketSession session = new StandardWebSocketClient()
                .execute(new TextWebSocketHandler() {
                    @Override
                    protected void handleTextMessage(WebSocketSession s, TextMessage message) {
                        messages.add(message.getPayload());
                    }
                }, "ws://localhost:" + port + "/ws/devices")
                .get(10, TimeUnit.SECONDS);

        // 3. 订阅并等待 snapshot
        session.sendMessage(new TextMessage("{\"action\":\"subscribe\",\"deviceId\":1}"));
        JsonNode snapshot = awaitMessage(messages, "snapshot");
        assertThat(snapshot.path("payload").path("layout").path("columns").asInt()).isGreaterThan(0);
        assertThat(snapshot.path("payload").path("drives").isArray()).isTrue();

        // 4. 下发旋转命令，等待 DRUM_ROTATED 事件
        postJson("/api/devices/drum/rotate", "{\"deviceId\":1,\"column\":1}");
        JsonNode event = awaitMessage(messages, null, "DRUM_ROTATED");
        assertThat(event.path("event").asText()).isEqualTo("DRUM_ROTATED");

        session.close();
    }

    private JsonNode awaitMessage(BlockingQueue<String> messages, String type) throws Exception {
        return awaitMessage(messages, type, null);
    }

    private JsonNode awaitMessage(BlockingQueue<String> messages, String type, String eventName) throws Exception {
        long deadline = System.currentTimeMillis() + 15_000;
        while (System.currentTimeMillis() < deadline) {
            String payload = messages.poll(1, TimeUnit.SECONDS);
            if (payload == null) {
                continue;
            }
            JsonNode node = objectMapper.readTree(payload);
            boolean typeMatch = type == null || type.equals(node.path("type").asText());
            boolean eventMatch = eventName == null || eventName.equals(node.path("event").asText());
            if (typeMatch && eventMatch) {
                return node;
            }
        }
        throw new AssertionError("未在超时时间内收到期望报文 | type=" + type + ", event=" + eventName);
    }

    private void postJson(String path, String body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        restTemplate.postForEntity(path, new HttpEntity<>(body, headers), String.class);
    }
}
