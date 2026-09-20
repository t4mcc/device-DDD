package org.dxy.infrastructure.listener;

import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.listener.EventListener;
import org.dxy.domain.event.alarm.AlarmRaisedEvent;
import org.dxy.domain.event.alarm.TaskTimeoutEvent;
import org.dxy.domain.event.task.TaskFailedEvent;
import org.dxy.infrastructure.service.AlarmViewService;
import org.dxy.type.po.AlarmViewPO;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class AlarmViewListener implements EventListener<AlarmRaisedEvent> {

    private final AlarmViewService service;

    @Subscribe
    @Override
    public void on(AlarmRaisedEvent event) {
        AlarmViewPO po = AlarmViewPO.builder()
                .alarmType(event.alarmType())
                .taskId(event.taskId() != null ? event.taskId().value() : null)
                .deviceId(event.deviceId() != null ? event.deviceId().value() : null)
                .errorMessage(event.errorMessage())
                .build();
        service.insert(po);
        log.info("[AlarmView] 告警投影 | type={}, taskId={}", event.alarmType(), event.taskId() != null ? event.taskId().value() : null);
    }

    @Subscribe
    public void on(TaskFailedEvent event) {
        AlarmViewPO po = AlarmViewPO.builder()
                .alarmType("TASK_FAILED")
                .taskId(event.taskId().value())
                .taskType(event.taskType() != null ? event.taskType().name() : null)
                .errorCode(event.errorCode())
                .errorMessage(event.errorReason())
                .build();
        service.insert(po);
        log.info("[AlarmView] 任务失败告警投影 | taskId={}", event.taskId().value());
    }

    @Subscribe
    public void on(TaskTimeoutEvent event) {
        AlarmViewPO po = AlarmViewPO.builder()
                .alarmType("TASK_TIMEOUT")
                .taskId(event.taskId().value())
                .errorMessage("超时类型: " + event.timeoutType() + ", 超时时长: " + event.timeoutDuration() + "ms")
                .build();
        service.insert(po);
        log.info("[AlarmView] 任务超时告警投影 | taskId={}", event.taskId().value());
    }
}
