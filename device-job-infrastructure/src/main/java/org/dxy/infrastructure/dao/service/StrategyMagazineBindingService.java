package org.dxy.infrastructure.dao.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.dxy.type.po.StrategyMagazineBindingPO;

import java.util.Collection;

public interface StrategyMagazineBindingService extends IService<StrategyMagazineBindingPO> {

    boolean removePhysicallyByStrategyIds(Collection<Long> strategyIds);
}
