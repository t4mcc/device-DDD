package org.dxy.infrastructure.dao.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.dxy.type.po.FileCrossDiscPO;

import java.util.Collection;

public interface FileCrossDiscService extends IService<FileCrossDiscPO> {

    boolean removePhysicallyByFileIds(Collection<Long> fileIds);
}
