package org.dxy.domain.model.strategy;

import org.dxy.domain.model.aggregate.Migrate;

/**
 * 回迁还盘策略接口。
 *
 * <p>根据业务规则决定回迁完成后是否需要还盘。</p>
 */
public interface MigrateReturnStrategy {

    /**
     * 判断是否需要还盘。
     *
     * @param migrate 回迁聚合实例
     * @return true 表示需要还盘，false 表示不需要还盘（流程直接结束）
     */
    boolean shouldReturn(Migrate migrate);
}
