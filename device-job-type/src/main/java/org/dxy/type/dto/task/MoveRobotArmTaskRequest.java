package org.dxy.type.dto.task;

/** MoveRobotArmTaskRequest 任务请求。 */
public record MoveRobotArmTaskRequest(Long deviceId, Integer layer, Integer slot) {}
