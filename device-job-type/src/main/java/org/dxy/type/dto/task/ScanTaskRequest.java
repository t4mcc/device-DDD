package org.dxy.type.dto.task;

/** ScanTaskRequest 对外任务请求：只使用资源 ID。 */
public record ScanTaskRequest(Long discId, Long targetDriveId) {}
