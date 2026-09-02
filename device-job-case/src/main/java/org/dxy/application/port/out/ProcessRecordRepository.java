package org.dxy.application.port.out;

import org.dxy.type.constant.FlowType;

import java.time.LocalDateTime;

/**
 * 流程记录仓储端口（Case 层 outgoing port）。
 */
public interface ProcessRecordRepository {

    void save(Long flowId, FlowType flowType,
              String step, String stepStatus,
              String commandName, String commandStatus, String commandParams,
              String errorCode, String errorMessage,
              LocalDateTime startTime, LocalDateTime endTime);
}
