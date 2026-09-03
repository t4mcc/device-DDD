package org.dxy.application.port.out;

import org.dxy.type.constant.FlowType;

import java.time.LocalDateTime;

public interface ProcessRecordRepository {

    void save(Long flowId, FlowType flowType,
              String step, String stepStatus,
              String commandParams,
              String errorCode, String errorMessage,
              LocalDateTime startTime, LocalDateTime endTime);
}
