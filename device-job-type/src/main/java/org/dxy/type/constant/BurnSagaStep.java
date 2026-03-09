package org.dxy.type.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @ description: 刻录Saga步骤枚举
 * @ author: dxy
 * @ createTime: 2026/2/27
 */
@Getter
@AllArgsConstructor
public enum BurnSagaStep {
    
    MOVE_DISC("MOVE_DISC", "移盘"),
    BURN_DISC("BURN_DISC", "刻录"),
    RETURN_DISC("RETURN_DISC", "还盘");

    private final String code;
    private final String description;
}