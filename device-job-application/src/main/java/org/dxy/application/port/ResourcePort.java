package org.dxy.application.port;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.dxy.api.po.ResourcePO;

import java.util.Map;

public interface ResourcePort {
    long count();

    Map<String, Long> countByStatus();

    Map<String, Long> countByType();
}
