package org.dxy.cases.port.in.command;

import org.dxy.domain.command.alarm.AcknowledgeAlarmCommand;

/**
 * 用例接口：确认告警
 */
public interface AcknowledgeAlarmUseCase {
    void execute(AcknowledgeAlarmCommand command);
}
