package org.dxy.type.dto.task;

/** ClearDriveFaultTaskRequest 任务请求。 */
public record ClearDriveFaultTaskRequest(Long deviceId, Long driveId) {}
