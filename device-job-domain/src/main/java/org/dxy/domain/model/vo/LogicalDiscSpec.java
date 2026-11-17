package org.dxy.domain.model.vo;

import lombok.Builder;
import org.dxy.domain.model.vo.id.StrategyId;

/**
 * 值对象：逻辑盘创建规格。
 * <p>把“所属策略”和“由该策略型号推导出的逻辑容量”绑定为一个不可变整体。</p>
 */
@Builder
public record LogicalDiscSpec(
        StrategyId strategyId,
        /** 逻辑盘真实容量（字节）。 */
        long capacityBytes
) {

    public LogicalDiscSpec {
        if (capacityBytes <= 0) {
            throw new IllegalArgumentException("逻辑盘容量必须大于0");
        }
    }

    public static LogicalDiscSpec of(StrategyId strategyId, long capacityBytes) {
        return LogicalDiscSpec.builder()
                .strategyId(strategyId)
                .capacityBytes(capacityBytes)
                .build();
    }

    public boolean hasStrategy() {
        return strategyId != null;
    }
}
