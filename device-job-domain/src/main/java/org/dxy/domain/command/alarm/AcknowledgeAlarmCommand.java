package org.dxy.domain.command.alarm;

import lombok.Builder;
import org.dxy.domain.command.Command;

/**
 * 命令：确认告警（读模型操作，不产生领域事件）
 */
@Builder
public record AcknowledgeAlarmCommand(
        Long alarmId,
        Long operatorId
) implements Command {
}
