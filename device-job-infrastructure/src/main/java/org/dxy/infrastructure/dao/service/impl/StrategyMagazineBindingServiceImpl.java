package org.dxy.infrastructure.dao.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.dxy.infrastructure.dao.mapper.StrategyMagazineBindingMapper;
import org.dxy.infrastructure.dao.service.StrategyMagazineBindingService;
import org.dxy.type.po.StrategyMagazineBindingPO;
import org.springframework.stereotype.Service;

@Service
public class StrategyMagazineBindingServiceImpl
        extends ServiceImpl<StrategyMagazineBindingMapper, StrategyMagazineBindingPO>
        implements StrategyMagazineBindingService {

    @Override
    public boolean removePhysicallyByStrategyIds(java.util.Collection<Long> strategyIds) {
        return strategyIds.isEmpty() || baseMapper.deletePhysicallyByStrategyIds(strategyIds) >= 0;
    }
}
