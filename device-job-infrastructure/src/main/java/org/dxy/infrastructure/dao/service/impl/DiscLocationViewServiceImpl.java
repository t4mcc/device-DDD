package org.dxy.infrastructure.dao.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.dxy.infrastructure.dao.mapper.DiscLocationViewMapper;
import org.dxy.infrastructure.dao.service.DiscLocationViewService;
import org.dxy.type.po.DiscLocationViewPO;
import org.springframework.stereotype.Service;

@Service
public class DiscLocationViewServiceImpl extends ServiceImpl<DiscLocationViewMapper, DiscLocationViewPO> implements DiscLocationViewService {
}