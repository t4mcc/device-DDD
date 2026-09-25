package org.dxy.type.dto.task;

/** 取消任务请求 */
public record CancelTaskRequest(Long taskId, String reason) {
}
