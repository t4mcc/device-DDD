package org.dxy.cases.alarm;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.listener.EventListener;
import org.dxy.domain.event.alarm.AlarmRaisedEvent;
import org.dxy.domain.event.robot.DiscDropAbnormalEvent;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.IdGenerator;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 告警服务：消费失败事件并发出告警（单一发布者 AlarmRaised）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AlarmService implements EventListener<DiscDropAbnormalEvent> {

    private final EventBus eventBus;
    private final IdGenerator idGenerator;

    public void raiseAlarm(String alarmType, TaskId taskId, DeviceId deviceId, String errorMessage) {
        raiseAlarm(alarmType, taskId, deviceId, null, errorMessage);
    }

    private void raiseAlarm(String alarmType, TaskId taskId, DeviceId deviceId,
                            String errorCode, String errorMessage) {
        log.warn("[AlarmService] alarm raised | type={}, taskId={}, deviceId={}, message={}",
                alarmType, taskId != null ? taskId.value() : null, deviceId, errorMessage);
        eventBus.post(AlarmRaisedEvent.builder()
                .alarmId(idGenerator.generateId())
                .alarmType(alarmType)
                .taskId(taskId)
                .deviceId(deviceId)
                .errorCode(errorCode)
                .errorMessage(errorMessage)
                .raisedTime(LocalDateTime.now())
                .build());
    }

    @Subscribe
    @Override
    public void on(DiscDropAbnormalEvent event) {
        raiseAlarm("DISC_DROP_ABNORMAL", event.taskId(), event.deviceId(), event.errorCode(),
                "掉盘/卡盘异常暂态: " + event.abnormalPosition());
    }
}
