package org.dxy.type.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @ description: Saga类型枚举
 * @ author: dxy
 * @ createTime: 2026/2/27
 */
@Getter
@AllArgsConstructor
public enum SagaType {
    
    BURN_TASK("BURN_TASK", "刻录任务"),
    COPY_TASK("COPY_TASK", "拷贝任务"),
    MIGRATE_TASK("MIGRATE_TASK", "迁移任务");

    private final String code;
    private final String description;
}