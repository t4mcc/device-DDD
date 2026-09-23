package org.dxy.domain.command.alarm;

import lombok.Builder;
import org.dxy.domain.command.Command;

@Builder
public record AcknowledgeAlarmCommand(
        Long alarmId,
        Long operatorId
) implements Command {
}
