package org.dxy.infrastructure.dao.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.dxy.infrastructure.dao.mapper.LogicalDiscFileMapper;
import org.dxy.infrastructure.dao.service.LogicalDiscFileService;
import org.dxy.type.po.LogicalDiscFilePO;
import org.springframework.stereotype.Service;

@Service
public class LogicalDiscFileServiceImpl extends ServiceImpl<LogicalDiscFileMapper, LogicalDiscFilePO>
        implements LogicalDiscFileService {
}
