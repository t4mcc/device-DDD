package org.dxy.type.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum TaskType {
    BURN("BURN", "burn task"),
    SCAN("SCAN", "scan task"),
    MIGRATE("MIGRATE", "migrate task");

    private final String code;
    private final String description;
}
