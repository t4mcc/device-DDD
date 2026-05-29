package org.dxy.infrastructure.dao.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.dxy.type.po.DiscPo;
import org.dxy.infrastructure.dao.mapper.DiscMapper;
import org.dxy.infrastructure.dao.service.DiscService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DiscServiceImpl extends ServiceImpl<DiscMapper, DiscPo> implements DiscService {
    @Override
    public List<DiscPo> findAvailableDiscIds() {
        return this.list();
    }
}
