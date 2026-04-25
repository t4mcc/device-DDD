package org.dxy.type.constant;

import lombok.AllArgsConstructor;

@AllArgsConstructor
public enum StepStatus {

    INIT("INIT", "初始化"),
    RUNNING("RUNNING", "执行中"),
    SUCCESS("SUCCESS", "已完成"),
    FAILED("FAILED", "失败");

    private final String code;
    private final String desc;
}
