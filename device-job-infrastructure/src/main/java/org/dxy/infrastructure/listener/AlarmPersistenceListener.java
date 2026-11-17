package org.dxy.infrastructure.listener;

import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.listener.EventListener;
import org.dxy.domain.event.alarm.AlarmAcknowledgedEvent;
import org.dxy.domain.event.alarm.AlarmRaisedEvent;
import org.dxy.infrastructure.dao.service.AlarmRecordService;
import org.dxy.type.po.AlarmPO;
import org.springframework.stereotype.Component;

/** 告警写侧持久化：只操作 alarm 表。 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AlarmPersistenceListener implements EventListener<AlarmRaisedEvent> {

    private final AlarmRecordService alarmService;

    @Subscribe
    @Override
    public void on(AlarmRaisedEvent event) {
        AlarmPO po = AlarmPO.builder()
                .id(event.alarmId())
                .alarmType(event.alarmType())
                .taskId(event.taskId() != null ? event.taskId().value() : null)
                .deviceId(event.deviceId() != null ? event.deviceId().value() : null)
                .errorCode(event.errorCode())
                .errorMessage(event.errorMessage())
                .raisedTime(event.raisedTime())
                .acknowledged(0)
                .build();
        alarmService.save(po);
        log.info("[Alarm] 告警写入 | alarmId={}, type={}, taskId={}",
                event.alarmId(), event.alarmType(), event.taskId());
    }

    @Subscribe
    public void on(AlarmAcknowledgedEvent event) {
        AlarmPO po = alarmService.getById(event.alarmId());
        if (po == null) {
            return;
        }
        po.setAcknowledged(1);
        alarmService.updateById(po);
        log.info("[Alarm] 确认 | alarmId={}, operatorId={}", event.alarmId(), event.operatorId());
    }

}
