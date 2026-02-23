package org.dxy.application.port;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;

public interface EventPort {
    long count();

    void clearAll();
}
