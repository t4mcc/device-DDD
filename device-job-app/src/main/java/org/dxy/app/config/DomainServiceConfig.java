package org.dxy.app.config;

import org.dxy.domain.port.DeviceExecution;
import org.dxy.domain.service.DiscMoveService;
import org.dxy.domain.service.impl.DiscMoveServiceImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 领域服务装配：领域层不依赖 Spring，由应用层显式注册为 Bean。
 */
@Configuration
public class DomainServiceConfig {

    @Bean
    public DiscMoveService discMoveService(DeviceExecution deviceExecution) {
        return new DiscMoveServiceImpl(deviceExecution);
    }
}
