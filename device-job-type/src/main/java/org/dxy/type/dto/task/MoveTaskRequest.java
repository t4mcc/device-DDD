package org.dxy.type.dto.task;

/** 创建单纯移动任务请求 */
public record MoveTaskRequest(
        Long taskId,
        String businessSource,
        Integer sourceColumn,
        Integer sourceLayer,
        Integer sourceSlot,
        Integer sourceDiscIndex,
        Integer targetColumn,
        Integer targetLayer,
        Integer targetSlot,
        Integer targetDiscIndex
) {
}
