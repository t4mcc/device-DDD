package org.dxy.cases.port.in.command;

import org.dxy.domain.command.alarm.AcknowledgeAlarmCommand;

public interface AcknowledgeAlarmUseCase {
    void execute(AcknowledgeAlarmCommand command);
}
