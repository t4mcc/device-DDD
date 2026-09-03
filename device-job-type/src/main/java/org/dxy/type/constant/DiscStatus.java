package org.dxy.type.constant;

public enum DiscStatus {
    AVAILABLE,   // 可用（空白可用）
    ALLOCATED,   // 已被任务占用
    IN_DRIVE,    // 在光驱中
    UNAVAILABLE  // 不可用（坏盘/异常）
}
