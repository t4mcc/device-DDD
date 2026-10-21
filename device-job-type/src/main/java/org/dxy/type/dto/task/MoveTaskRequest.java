package org.dxy.type.dto.task;

/**
 * 创建装盘任务请求：只需要光盘 ID 与目标光驱 ID。
 * <p>taskId、businessSource 由后端生成/取默认值，源槽位由光盘台账解析。</p>
 */
public record MoveTaskRequest(
        Long discId,
        Long targetDriveId
) {
}
