package org.dxy.app.config;

import lombok.RequiredArgsConstructor;
import org.dxy.infrastructure.ws.DeviceWebSocketHandler;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/**
 * 设备实时通道配置：注册 {@link DeviceWebSocketHandler} 到 /ws/devices。
 * <p>开发期允许任意来源（与现有 CORS 放行策略一致）；项目无 Spring Security，
 * 故无需额外放行规则。</p>
 */
@Configuration
@EnableWebSocket
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketConfigurer {

    private final DeviceWebSocketHandler deviceWebSocketHandler;

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(deviceWebSocketHandler, "/ws/devices")
                .setAllowedOriginPatterns("*");
    }
}
