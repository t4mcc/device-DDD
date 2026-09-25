package org.dxy.infrastructure.dao.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.dxy.infrastructure.dao.mapper.DiscMapper;
import org.dxy.infrastructure.dao.service.DiscService;
import org.dxy.type.po.DiscPO;
import org.springframework.stereotype.Service;

@Service
public class DiscServiceImpl extends ServiceImpl<DiscMapper, DiscPO> implements DiscService {
}
