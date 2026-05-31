package org.dxy.type.event.device;

public record DiscReturnCompleted(
        Long taskId,
        String taskType,
        Long discId,
        Long driveId,
        boolean success,
        String errorCode,
        String errorMessage
) {}
