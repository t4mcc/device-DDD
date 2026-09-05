package org.dxy.infrastructure.dao.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.dxy.type.po.PolicyPO;
import org.dxy.infrastructure.dao.mapper.PolicyMapper;
import org.dxy.infrastructure.dao.service.PolicyService;
import org.springframework.stereotype.Service;

@Service
public class PolicyServiceImpl extends ServiceImpl<PolicyMapper, PolicyPO> implements PolicyService {
}
