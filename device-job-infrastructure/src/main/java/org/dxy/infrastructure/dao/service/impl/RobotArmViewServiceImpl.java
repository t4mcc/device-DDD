package org.dxy.infrastructure.dao.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.dxy.infrastructure.dao.mapper.RobotArmViewMapper;
import org.dxy.infrastructure.dao.service.RobotArmViewService;
import org.dxy.type.po.RobotArmViewPO;
import org.springframework.stereotype.Service;

@Service
public class RobotArmViewServiceImpl extends ServiceImpl<RobotArmViewMapper, RobotArmViewPO> implements RobotArmViewService {
}