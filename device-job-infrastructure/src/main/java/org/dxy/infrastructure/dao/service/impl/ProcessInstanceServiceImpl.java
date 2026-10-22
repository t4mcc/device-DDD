package org.dxy.infrastructure.dao.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.dxy.infrastructure.dao.mapper.ProcessInstanceMapper;
import org.dxy.infrastructure.dao.service.ProcessInstanceService;
import org.dxy.type.po.ProcessInstancePO;
import org.springframework.stereotype.Service;

@Service
public class ProcessInstanceServiceImpl
        extends ServiceImpl<ProcessInstanceMapper, ProcessInstancePO>
        implements ProcessInstanceService {
}
