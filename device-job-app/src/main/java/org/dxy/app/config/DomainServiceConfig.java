package org.dxy.app.config;

import org.dxy.cases.port.out.DeviceExecution;
import org.dxy.domain.service.DiscMoveDomainService;
import org.dxy.domain.service.LogicalDiscAllocationService;
import org.dxy.domain.service.StrategyMagazineService;
import org.dxy.cases.service.impl.DiscMoveDomainServiceImpl;
import org.dxy.domain.service.impl.LogicalDiscAllocationServiceImpl;
import org.dxy.domain.service.impl.StrategyMagazineServiceImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 领域服务装配：领域层不依赖 Spring，由应用层显式注册为 Bean。
 */
@Configuration
public class DomainServiceConfig {

    @Bean
    public DiscMoveDomainService discMoveService(DeviceExecution deviceExecution) {
        return new DiscMoveDomainServiceImpl(deviceExecution);
    }

    @Bean
    public LogicalDiscAllocationService logicalDiscAllocationService() {
        return new LogicalDiscAllocationServiceImpl();
    }

    @Bean
    public StrategyMagazineService strategyMagazineService() {
        return new StrategyMagazineServiceImpl();
    }
}
