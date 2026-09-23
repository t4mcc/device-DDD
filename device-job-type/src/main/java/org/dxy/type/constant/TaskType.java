package org.dxy.type.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum TaskType {
    BURN("BURN", "刻录任务"),
    SCAN("SCAN", "扫描任务"),
    MIGRATE("MIGRATE", "回迁任务"),
    MOVE("MOVE", "单纯移动任务");

    private final String code;
    private final String description;
}
