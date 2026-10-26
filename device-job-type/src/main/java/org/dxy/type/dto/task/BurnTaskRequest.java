package org.dxy.type.dto.task;

/** BurnTaskRequest 任务请求：discId 或源位置 + 目标光驱 ID。 */
public record BurnTaskRequest(Long discId, Long targetDriveId,
                              Integer column, Integer layer, Integer slot, Integer discIndex) {}
