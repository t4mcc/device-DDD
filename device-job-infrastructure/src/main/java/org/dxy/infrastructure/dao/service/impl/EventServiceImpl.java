package org.dxy.infrastructure.dao.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.dxy.type.po.DomainEventPO;
import org.dxy.infrastructure.dao.mapper.EventMapper;
import org.dxy.infrastructure.dao.service.EventService;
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