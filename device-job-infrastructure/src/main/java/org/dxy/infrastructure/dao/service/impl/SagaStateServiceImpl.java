package org.dxy.infrastructure.dao.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.dxy.infrastructure.dao.mapper.SagaStateMapper;
import org.dxy.infrastructure.dao.service.SagaStateService;
import org.dxy.type.po.SagaStatePO;
import org.springframework.stereotype.Service;

@Service
public class SagaStateServiceImpl extends ServiceImpl<SagaStateMapper, SagaStatePO> implements SagaStateService {
}
