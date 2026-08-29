package org.dxy.infrastructure.dao.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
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

    @Override
    public boolean claimIf(Long id, String expectedStatus, String targetStatus) {
        LambdaUpdateWrapper<DiscPO> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(DiscPO::getId, id)
                .eq(DiscPO::getStatus, expectedStatus)
                .set(DiscPO::getStatus, targetStatus);
        return this.update(wrapper);
    }
}
