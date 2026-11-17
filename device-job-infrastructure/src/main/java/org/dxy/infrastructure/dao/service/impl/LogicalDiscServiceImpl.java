package org.dxy.infrastructure.dao.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.dxy.infrastructure.dao.mapper.LogicalDiscMapper;
import org.dxy.infrastructure.dao.service.LogicalDiscService;
import org.dxy.type.po.LogicalDiscPO;
import org.springframework.stereotype.Service;

@Service
public class LogicalDiscServiceImpl extends ServiceImpl<LogicalDiscMapper, LogicalDiscPO>
        implements LogicalDiscService {
}
