package org.dxy.application.port;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.dxy.api.po.TaskPO;
import org.dxy.domain.constant.TaskStatus;

import java.util.Map;

public interface TaskPort {
    long count();

    Map<String, Long> countByStatus();

    void clearAll();
}
