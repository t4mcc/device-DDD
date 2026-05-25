package org.dxy.type.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

@Getter
@AllArgsConstructor
public enum TaskType {

    SCAN("SCAN", "扫描任务"),
    FETCH("FETCH", "抓取任务"),
    BURN("BURN", "刻录任务"),
    MIGRATE("MIGRATE", "回迁任务"),
    CLEANUP("CLEANUP", "清理任务"),
    COMPOSITE("COMPOSITE", "综合任务");

    private final String code;
    private final String description;
}
