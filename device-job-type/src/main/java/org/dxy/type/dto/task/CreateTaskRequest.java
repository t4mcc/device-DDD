package org.dxy.type.dto.task;

/** 创建任务请求（刻录/扫描/回迁共用） */
public record CreateTaskRequest(Long taskId, String businessSource, Long targetDriveId) {
}
