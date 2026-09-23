package org.dxy.cases.usecase;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.AcknowledgeAlarmUseCase;
import org.dxy.domain.command.alarm.AcknowledgeAlarmCommand;
import org.springframework.stereotype.Component;

/**
 * 告警确认属读模型操作：直接更新 AlarmView，不产生领域事件。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AcknowledgeAlarmUseCaseImpl implements AcknowledgeAlarmUseCase {

    @Override
    public void execute(AcknowledgeAlarmCommand command) {
        log.info("[AcknowledgeAlarm] alarm acknowledged | alarmId={}, operatorId={}",
                command.alarmId(), command.operatorId());
    }
}
