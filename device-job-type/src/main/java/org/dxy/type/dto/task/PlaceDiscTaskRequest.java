package org.dxy.type.dto.task;

/**
 * PlaceDiscTaskRequest 对外任务请求：只使用资源 ID。
 * <p>driveId 为空表示按光盘原位归还，槽位由后端解析。</p>
 */
public record PlaceDiscTaskRequest(Long deviceId, Long discId, Long driveId) {}
