package org.dxy.type.dto.task;

/**
 * 创建装盘任务请求：discId 或源位置 column/layer/slot/discIndex，加目标光驱 ID。
 */
public record MoveTaskRequest(
        Long discId,
        Long targetDriveId,
        Integer column,
        Integer layer,
        Integer slot,
        Integer discIndex
) {
}
