package org.dxy.infrastructure.dao.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.dxy.infrastructure.dao.mapper.AlarmMapper;
import org.dxy.infrastructure.dao.service.AlarmRecordService;
import org.dxy.type.po.AlarmPO;
import org.springframework.stereotype.Service;

@Service
public class AlarmRecordServiceImpl extends ServiceImpl<AlarmMapper, AlarmPO>
        implements AlarmRecordService {
}
