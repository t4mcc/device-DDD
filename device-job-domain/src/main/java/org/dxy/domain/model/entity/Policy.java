package org.dxy.domain.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.dxy.domain.model.vo.id.PolicyId;
import org.dxy.type.constant.BurnMode;
import org.dxy.type.constant.DiscType;

/**
 * 策略实体。
 *
 * <p>定义回迁流程的配置：是否还盘、光盘类型、刻录模式。</p>
 */
@Getter
@Builder
@AllArgsConstructor
public class Policy {

    private PolicyId policyId;
    private boolean returnAfterMigrate;
    private DiscType discType;
    private BurnMode burnMode;
}
