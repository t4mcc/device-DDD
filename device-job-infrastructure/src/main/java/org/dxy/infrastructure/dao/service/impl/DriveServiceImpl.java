package org.dxy.infrastructure.dao.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.dxy.infrastructure.dao.mapper.DriveMapper;
import org.dxy.infrastructure.dao.service.DriveService;
import org.dxy.type.po.DrivePO;
import org.springframework.stereotype.Service;

@Service
public class DriveServiceImpl extends ServiceImpl<DriveMapper, DrivePO> implements DriveService {
}