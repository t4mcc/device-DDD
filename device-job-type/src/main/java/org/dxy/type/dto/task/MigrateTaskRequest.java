package org.dxy.type.dto.task;

/** MigrateTaskRequest 对外任务请求：只使用资源 ID。 */
public record MigrateTaskRequest(Long discId, Long targetDriveId) {}
