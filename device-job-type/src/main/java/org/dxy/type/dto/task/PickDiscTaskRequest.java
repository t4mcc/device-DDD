package org.dxy.type.dto.task;

/** PickDiscTaskRequest 对外任务请求：只使用资源 ID。 */
public record PickDiscTaskRequest(Long deviceId, Long discId) {}
