package org.dxy.infrastructure.dao.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.dxy.infrastructure.dao.mapper.OperationStrategyMapper;
import org.dxy.infrastructure.dao.service.OperationStrategyService;
import org.dxy.type.po.OperationStrategyPO;
import org.springframework.stereotype.Service;

@Service
public class OperationStrategyServiceImpl extends ServiceImpl<OperationStrategyMapper, OperationStrategyPO>
        implements OperationStrategyService {
}
