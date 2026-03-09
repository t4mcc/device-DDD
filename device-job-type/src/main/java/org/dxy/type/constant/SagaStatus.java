package org.dxy.type.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @ description: Saga状态枚举
 * @ author: dxy
 * @ createTime: 2026/2/27
 */
@Getter
@AllArgsConstructor
public enum SagaStatus {
    
    PENDING("PENDING", "待执行"),
    RUNNING("RUNNING", "执行中"),
    SUCCESS("SUCCESS", "成功"),
    FAILED("FAILED", "失败");

    private final String code;
    private final String description;
}