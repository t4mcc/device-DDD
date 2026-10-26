package org.dxy.type.dto.task;

/** CloseMagazineTaskRequest 任务请求：magazineId 或 column/layer/slot 二选一。 */
public record CloseMagazineTaskRequest(Long deviceId, Long magazineId,
                                       Integer column, Integer layer, Integer slot) {}
