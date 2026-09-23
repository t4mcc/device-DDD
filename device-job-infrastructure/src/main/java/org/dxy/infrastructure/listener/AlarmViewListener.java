package org.dxy.infrastructure.listener;

import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.listener.EventListener;
import org.dxy.domain.event.alarm.AlarmRaisedEvent;
import org.dxy.domain.event.robot.DiscDropAbnormalEvent;
import org.dxy.infrastructure.dao.mapper.AlarmViewMapper;
import org.dxy.type.po.AlarmViewPO;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 告警视图读模型投影（AlarmView）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AlarmViewListener implements EventListener<AlarmRaisedEvent> {

    private final AlarmViewMapper mapper;

    @Subscribe
    @Override
    public void on(AlarmRaisedEvent event) {
        insert(event.alarmType(), event.taskId() != null ? event.taskId().value() : null,
                event.deviceId(), null, event.errorMessage());
    }

    @Subscribe
    public void on(DiscDropAbnormalEvent event) {
        insert("DISC_DROP_ABNORMAL", event.taskId().value(), null, event.errorCode(),
                "掉盘/卡盘异常暂态: " + event.abnormalPosition());
    }

    private void insert(String alarmType, Long taskId, Long deviceId, String errorCode, String errorMessage) {
        AlarmViewPO po = AlarmViewPO.builder()
                .alarmType(alarmType)
                .taskId(taskId)
                .deviceId(deviceId)
                .errorCode(errorCode)
                .errorMessage(errorMessage)
                .raisedTime(LocalDateTime.now())
                .acknowledged(0)
                .build();
        mapper.insert(po);
        log.info("[AlarmView] 告警投影 | type={}, taskId={}, message={}", alarmType, taskId, errorMessage);
    }
}
