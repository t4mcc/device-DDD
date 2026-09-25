package org.dxy.infrastructure.dao.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.dxy.infrastructure.dao.mapper.DeviceMapper;
import org.dxy.infrastructure.dao.service.DeviceService;
import org.dxy.type.po.DevicePO;
import org.springframework.stereotype.Service;

@Service
public class DeviceServiceImpl extends ServiceImpl<DeviceMapper, DevicePO> implements DeviceService {
}