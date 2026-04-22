package org.dxy.type.constant;

import lombok.AllArgsConstructor;

@AllArgsConstructor
public enum BurnTaskStatus {
    INIT("INIT", "初始化"),
    IN_PROGRESS("IN_PROGRESS", "执行中"),
    COMPLETED("COMPLETED", "已完成"),
    FAILED("FAILED", "失败");

    private final String code;
    private final String desc;
}
