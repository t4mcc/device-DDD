package org.dxy.infrastructure.persistent.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.dxy.api.po.ResourcePO;

import java.util.Map;

public interface ResourceService extends IService<ResourcePO> {
    Map<String, Long> countByStatus();

    Map<String, Long> countByType();

    void clearAll();
}
