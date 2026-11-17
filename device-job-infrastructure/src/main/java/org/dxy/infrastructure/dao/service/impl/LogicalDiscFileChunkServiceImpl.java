package org.dxy.infrastructure.dao.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.dxy.infrastructure.dao.mapper.LogicalDiscFileChunkMapper;
import org.dxy.infrastructure.dao.service.LogicalDiscFileChunkService;
import org.dxy.type.po.LogicalDiscFileChunkPO;
import org.springframework.stereotype.Service;

@Service
public class LogicalDiscFileChunkServiceImpl
        extends ServiceImpl<LogicalDiscFileChunkMapper, LogicalDiscFileChunkPO>
        implements LogicalDiscFileChunkService {
}
