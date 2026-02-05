package org.dxy.domain.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

@Getter
@AllArgsConstructor
public enum TaskType {

    BURN("burn", "刻录任务"),

    MIGRATE_BACK("fetch", "回迁任务"),

    COMPOSITE("composite", "综合任务"),

    CLEAN("clean", "清理任务");

    private final String code;
    private final String description;

    private static final Map<String, TaskType> CACHE =
            Arrays.stream(values())
                    .collect(Collectors.toMap(TaskType::getCode, t -> t));

    public static TaskType of(String code) {
        TaskType type = CACHE.get(code);
        if (type == null) {
            throw new IllegalArgumentException("未知的 TaskType code: " + code);
        }
        return type;
    }
}
