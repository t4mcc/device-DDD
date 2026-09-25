package org.dxy.infrastructure.dao.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.dxy.infrastructure.dao.mapper.AlarmViewMapper;
import org.dxy.infrastructure.dao.service.AlarmViewService;
import org.dxy.type.po.AlarmViewPO;
import org.springframework.stereotype.Service;

@Service
public class AlarmViewServiceImpl extends ServiceImpl<AlarmViewMapper, AlarmViewPO> implements AlarmViewService {
}