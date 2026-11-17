package org.dxy.infrastructure.dao.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.dxy.infrastructure.dao.mapper.FileCrossDiscMapper;
import org.dxy.infrastructure.dao.service.FileCrossDiscService;
import org.dxy.type.po.FileCrossDiscPO;
import org.springframework.stereotype.Service;

@Service
public class FileCrossDiscServiceImpl extends ServiceImpl<FileCrossDiscMapper, FileCrossDiscPO>
        implements FileCrossDiscService {

    @Override
    public boolean removePhysicallyByFileIds(java.util.Collection<Long> fileIds) {
        return fileIds.isEmpty() || baseMapper.deletePhysicallyByFileIds(fileIds) >= 0;
    }
}
