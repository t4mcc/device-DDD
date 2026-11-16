package org.dxy.app.config;

import org.dxy.domain.port.DeviceExecution;
import org.dxy.domain.service.DiscMoveDomainService;
import org.dxy.domain.service.LogicalDiscAllocationService;
import org.dxy.domain.service.LogicalDiscPackingSolver;
import org.dxy.domain.service.LogicalDiscAllocationStrategy;
import org.dxy.domain.service.LogicalDiscAllocationThreshold;
import org.dxy.domain.service.StrategyMagazineService;
import org.dxy.domain.service.impl.DiscMoveDomainServiceImpl;
import org.dxy.domain.service.impl.LogicalDiscAllocationServiceImpl;
import org.dxy.domain.service.impl.BranchAndBoundLogicalDiscPackingSolver;
import org.dxy.domain.service.impl.StrategyMagazineServiceImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;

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
    public LogicalDiscPackingSolver logicalDiscPackingSolver() {
        return new BranchAndBoundLogicalDiscPackingSolver();
    }

    @Bean
    public LogicalDiscAllocationThreshold logicalDiscAllocationThreshold(
            @Value("${device-job.logical-disc.small-file-threshold-bytes:1073741824}") long bytes) {
        return new LogicalDiscAllocationThreshold(bytes);
    }

    @Bean
    public LogicalDiscAllocationStrategy logicalDiscAllocationStrategy(
            LogicalDiscPackingSolver packingSolver, LogicalDiscAllocationThreshold threshold) {
        return new org.dxy.domain.service.impl.DefaultLogicalDiscAllocationStrategy(packingSolver, threshold);
    }

    @Bean
    public LogicalDiscAllocationService logicalDiscAllocationService(LogicalDiscAllocationStrategy strategy) {
        return new LogicalDiscAllocationServiceImpl(strategy);
    }

    @Bean
    public StrategyMagazineService strategyMagazineService() {
        return new StrategyMagazineServiceImpl();
    }
}
