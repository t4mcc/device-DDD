package org.dxy.type.dto.task;

/** PickDiscTaskRequest 任务请求：discId 或 column/layer/slot/discIndex 二选一。 */
public record PickDiscTaskRequest(Long deviceId, Long discId,
                                  Integer column, Integer layer, Integer slot, Integer discIndex) {}
