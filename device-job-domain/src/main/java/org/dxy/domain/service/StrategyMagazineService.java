package org.dxy.domain.service;

import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.aggregate.OperationStrategy;

/**
 * 策略-盘匣绑定领域服务：负责跨聚合校验，不访问 Repository。
 */
public interface StrategyMagazineService {

    void validateBinding(OperationStrategy strategy, Magazine magazine);
}
