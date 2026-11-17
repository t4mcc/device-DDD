package org.dxy.type.po;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("strategy_magazine_binding")
public class StrategyMagazineBindingPO extends BasePO {

    private Long strategyId;
    private Long magazineId;
}
