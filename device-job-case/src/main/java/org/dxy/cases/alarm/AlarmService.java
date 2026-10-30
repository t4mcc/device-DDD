package org.dxy.cases.alarm;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.event.alarm.AlarmRaisedEvent;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.TaskId;
import org.springframework.stereotype.Component;

/**
 * 告警服务：消费失败事件并发出告警（单一发布者 AlarmRaised）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AlarmService {

    private final EventBus eventBus;

    public void raiseAlarm(String alarmType, TaskId taskId, DeviceId deviceId, String errorMessage) {
        log.warn("[AlarmService] alarm raised | type={}, taskId={}, deviceId={}, message={}",
                alarmType, taskId != null ? taskId.value() : null, deviceId, errorMessage);
        eventBus.post(AlarmRaisedEvent.builder()
                .alarmType(alarmType)
                .taskId(taskId)
                .deviceId(deviceId)
                .errorMessage(errorMessage)
                .build());
    }
}
