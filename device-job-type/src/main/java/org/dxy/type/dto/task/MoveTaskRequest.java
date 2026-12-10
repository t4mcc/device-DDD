package org.dxy.type.dto.task;

/**
 * 创建移盘任务请求：光盘 ID + 目标位置（盘匣槽位或光驱）。
 * <p>只暴露资源 ID；源位置由后端根据光盘当前位置推导。</p>
 */
public record MoveTaskRequest(
        Long discId,
        Long targetDriveId,
        Long targetMagazineId,
        Integer targetSlotIndex
) {
}
