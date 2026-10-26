package org.dxy.type.dto.task;

/** CloseMagazineTaskRequest 对外任务请求：只使用资源 ID。 */
public record CloseMagazineTaskRequest(Long deviceId, Long magazineId) {}
