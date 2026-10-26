package org.dxy.type.dto.task;

/** OpenMagazineTaskRequest 对外任务请求：只使用资源 ID。 */
public record OpenMagazineTaskRequest(Long deviceId, Long magazineId) {}
