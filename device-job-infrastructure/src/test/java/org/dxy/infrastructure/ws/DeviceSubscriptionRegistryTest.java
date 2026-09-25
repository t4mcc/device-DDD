package org.dxy.infrastructure.ws;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.socket.WebSocketSession;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 订阅注册表：订阅/取消/按设备隔离/会话清理。
 */
class DeviceSubscriptionRegistryTest {

    private final DeviceSubscriptionRegistry registry = new DeviceSubscriptionRegistry();

    @AfterEach
    void tearDown() {
        registry.shutdown();
    }

    private WebSocketSession session(String id) {
        WebSocketSession session = mock(WebSocketSession.class);
        when(session.getId()).thenReturn(id);
        when(session.isOpen()).thenReturn(true);
        return session;
    }

    @Test
    void 订阅后可按设备取到会话() {
        WebSocketSession s1 = session("s1");
        registry.register(s1);
        registry.subscribe(s1, 1L);

        assertThat(registry.isSubscribed(s1, 1L)).isTrue();
        assertThat(registry.subscribersOf(1L)).containsExactly(registry.decorated(s1));
        assertThat(registry.subscribersOf(2L)).isEmpty();
    }

    @Test
    void 不同设备订阅互相隔离() {
        WebSocketSession s1 = session("s1");
        WebSocketSession s2 = session("s2");
        registry.register(s1);
        registry.register(s2);
        registry.subscribe(s1, 1L);
        registry.subscribe(s2, 2L);

        assertThat(registry.subscribersOf(1L)).containsExactly(registry.decorated(s1));
        assertThat(registry.subscribersOf(2L)).containsExactly(registry.decorated(s2));
        assertThat(registry.subscribedDeviceIds()).containsExactlyInAnyOrder(1L, 2L);
    }

    @Test
    void 取消订阅后不再收到推送() {
        WebSocketSession s1 = session("s1");
        registry.register(s1);
        registry.subscribe(s1, 1L);
        registry.unsubscribe(s1, 1L);

        assertThat(registry.isSubscribed(s1, 1L)).isFalse();
        assertThat(registry.subscribersOf(1L)).isEmpty();
        assertThat(registry.subscribedDeviceIds()).isEmpty();
    }

    @Test
    void 会话移除清理其全部订阅() {
        WebSocketSession s1 = session("s1");
        registry.register(s1);
        registry.subscribe(s1, 1L);
        registry.subscribe(s1, 2L);

        registry.remove(s1);

        assertThat(registry.subscribedDeviceIds()).isEmpty();
        assertThat(registry.subscribersOf(1L)).isEmpty();
        assertThat(registry.subscribersOf(2L)).isEmpty();
    }

    @Test
    void 多客户端订阅同一设备都能收到() {
        WebSocketSession s1 = session("s1");
        WebSocketSession s2 = session("s2");
        registry.register(s1);
        registry.register(s2);
        registry.subscribe(s1, 1L);
        registry.subscribe(s2, 1L);

        assertThat(registry.subscribersOf(1L))
                .containsExactlyInAnyOrder(registry.decorated(s1), registry.decorated(s2));
    }
}
