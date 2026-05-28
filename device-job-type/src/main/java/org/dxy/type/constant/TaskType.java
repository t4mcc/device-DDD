package org.dxy.type.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum TaskType {
    SCAN("SCAN", "scan task"),
    FETCH("FETCH", "fetch task"),
    DEVICE_CONFIG("DEVICE_CONFIG", "device config task"),
    BURN("BURN", "burn task"),
    MIGRATE("MIGRATE", "migrate task"),
    CLEANUP("CLEANUP", "cleanup task"),
    COMPOSITE("COMPOSITE", "deprecated composite task");

    private final String code;
    private final String description;
}
