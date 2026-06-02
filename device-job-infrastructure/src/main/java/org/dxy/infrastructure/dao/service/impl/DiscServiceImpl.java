package org.dxy.infrastructure.dao.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.dxy.type.constant.DiscStatus;
import org.dxy.type.po.DiscPO;
import org.dxy.infrastructure.dao.mapper.DiscMapper;
import org.dxy.infrastructure.dao.service.DiscService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DiscServiceImpl extends ServiceImpl<DiscMapper, DiscPO> implements DiscService {
    @Override
    public List<DiscPO> findAvailableDiscIds() {
        LambdaQueryWrapper<DiscPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DiscPO::getStatus, DiscStatus.AVAILABLE.name());
        return this.list(wrapper);
    }
}
