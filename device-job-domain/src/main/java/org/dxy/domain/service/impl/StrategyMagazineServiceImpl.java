package org.dxy.domain.service.impl;

import org.dxy.domain.exception.DomainException;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.aggregate.OperationStrategy;
import org.dxy.domain.service.StrategyMagazineService;

/**
 * 策略-盘匣绑定校验：策略和盘匣必须属于同一设备。
 */
public class StrategyMagazineServiceImpl implements StrategyMagazineService {

    @Override
    public void validateBinding(OperationStrategy strategy, Magazine magazine) {
        if (strategy == null || magazine == null) {
            throw new IllegalArgumentException("策略和盘匣不能为空");
        }
        if (strategy.getDeviceId() == null || magazine.getDeviceId() == null
                || !strategy.getDeviceId().equals(magazine.getDeviceId())) {
            throw new DomainException("策略与盘匣不属于同一设备");
        }
    }
}
