package org.dxy.infrastructure.listener;

import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.listener.EventListener;
import org.dxy.domain.event.alarm.AlarmAcknowledgedEvent;
import org.dxy.domain.event.alarm.AlarmRaisedEvent;
import org.dxy.domain.event.robot.DiscDropAbnormalEvent;
import org.dxy.infrastructure.dao.service.AlarmRecordService;
import org.dxy.type.po.AlarmPO;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/** 告警写侧持久化：只操作 alarm 表。 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AlarmPersistenceListener implements EventListener<AlarmRaisedEvent> {

    private final AlarmRecordService alarmService;

    @Subscribe
    @Override
    public void on(AlarmRaisedEvent event) {
        insert(event.alarmType(), event.taskId() != null ? event.taskId().value() : null,
                event.deviceId() != null ? event.deviceId().value() : null, null, event.errorMessage());
    }

    @Subscribe
    public void on(DiscDropAbnormalEvent event) {
        insert("DISC_DROP_ABNORMAL", event.taskId().value(), null, event.errorCode(),
                "掉盘/卡盘异常暂态: " + event.abnormalPosition());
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

    private void insert(String alarmType, Long taskId, Long deviceId,
                        String errorCode, String errorMessage) {
        AlarmPO po = AlarmPO.builder()
                .alarmType(alarmType)
                .taskId(taskId)
                .deviceId(deviceId)
                .errorCode(errorCode)
                .errorMessage(errorMessage)
                .raisedTime(LocalDateTime.now())
                .acknowledged(0)
                .build();
        alarmService.save(po);
        log.info("[Alarm] 告警写入 | type={}, taskId={}, message={}", alarmType, taskId, errorMessage);
    }
}
