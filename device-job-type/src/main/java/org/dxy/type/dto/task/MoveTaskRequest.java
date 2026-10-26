package org.dxy.type.dto.task;

/**
 * 创建装盘任务请求：只需要光盘 ID 与目标光驱 ID。
 */
public record MoveTaskRequest(
        Long discId,
        Long targetDriveId
) {
}
