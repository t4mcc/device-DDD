package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.AcknowledgeAlarmUseCase;
import org.dxy.domain.command.alarm.AcknowledgeAlarmCommand;
import org.dxy.domain.event.alarm.AlarmAcknowledgedEvent;
import org.springframework.stereotype.Component;

/**
 * 告警确认：发布事件，由写侧持久化监听器更新 alarm 表。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AcknowledgeAlarmUseCaseImpl implements AcknowledgeAlarmUseCase {

    private final EventBus eventBus;

    @Override
    public void execute(AcknowledgeAlarmCommand command) {
        eventBus.post(AlarmAcknowledgedEvent.builder()
                .alarmId(command.alarmId())
                .operatorId(command.operatorId())
                .build());
        log.info("[AcknowledgeAlarm] alarm acknowledged | alarmId={}, operatorId={}",
                command.alarmId(), command.operatorId());
    }
}
