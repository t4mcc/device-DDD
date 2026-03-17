package org.dxy.infrastructure.adapter;

import cn.hutool.core.lang.Snowflake;
import cn.hutool.core.util.IdUtil;
import org.dxy.domain.port.repository.IdGenerator;
import org.springframework.stereotype.Component;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/2/2 22:11
 */

@Component
public class HutoolIdGenerator implements IdGenerator {

    // 使用机器ID=1，数据中心ID=1
    private final Snowflake snowflake = IdUtil.getSnowflake();

    @Override
    public Long generateId() {
        return snowflake.nextId();
    }
}
