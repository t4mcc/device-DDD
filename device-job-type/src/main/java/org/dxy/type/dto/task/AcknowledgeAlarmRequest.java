package org.dxy.type.dto.task;

/** 确认告警请求 */
public record AcknowledgeAlarmRequest(Long alarmId, Long operatorId) {
}
