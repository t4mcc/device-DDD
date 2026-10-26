package org.dxy.type.dto.task;

/** PlaceDiscTaskRequest 任务请求。 */
public record PlaceDiscTaskRequest(Long deviceId, Long discId, Long driveId, Integer targetColumn, Integer targetLayer, Integer targetSlot, Integer targetDiscIndex) {}
