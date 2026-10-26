package org.dxy.type.dto.task;

/** BurnTaskRequest 对外任务请求：只使用资源 ID。 */
public record BurnTaskRequest(Long discId, Long targetDriveId) {}
