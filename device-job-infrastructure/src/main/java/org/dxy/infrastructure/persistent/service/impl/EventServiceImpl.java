package org.dxy.infrastructure.persistent.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.dxy.api.po.DomainEventPO;
import org.dxy.infrastructure.persistent.mapper.EventMapper;
import org.dxy.infrastructure.persistent.service.EventService;
import org.springframework.stereotype.Service;

/**
 * @description 事件服务实现
 * @author dxy
 * @createTime 2026/1/28 23:03
 */
@Service
public class EventServiceImpl extends ServiceImpl<EventMapper, DomainEventPO> implements EventService {
    @Override
    public void clearAll() {
        this.remove(new LambdaQueryWrapper<>());
    }
}