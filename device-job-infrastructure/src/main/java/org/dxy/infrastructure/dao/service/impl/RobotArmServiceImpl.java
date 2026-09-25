package org.dxy.infrastructure.dao.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.dxy.infrastructure.dao.mapper.RobotArmMapper;
import org.dxy.infrastructure.dao.service.RobotArmService;
import org.dxy.type.po.RobotArmPO;
import org.springframework.stereotype.Service;

@Service
public class RobotArmServiceImpl extends ServiceImpl<RobotArmMapper, RobotArmPO> implements RobotArmService {
}