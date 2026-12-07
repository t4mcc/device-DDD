package org.dxy.infrastructure.dao.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.dxy.infrastructure.dao.mapper.DiscSideMapper;
import org.dxy.infrastructure.dao.service.DiscSideService;
import org.dxy.type.po.DiscSidePO;
import org.springframework.stereotype.Service;

@Service
public class DiscSideServiceImpl extends ServiceImpl<DiscSideMapper, DiscSidePO> implements DiscSideService {
}
