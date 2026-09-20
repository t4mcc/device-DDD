package org.dxy.domain.model.compensation;

import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.event.alarm.AlarmRaisedEvent;
import org.dxy.domain.event.task.TaskFailedEvent;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class AlarmService {

    public void handleFailure(DomainEvent event) {
        if (event instanceof TaskFailedEvent failedEvent) {
            log.warn("[AlarmService] task failed alarm | taskId={}, errorCode={}, errorReason={}",
                    failedEvent.taskId().value(),
                    failedEvent.errorCode(),
                    failedEvent.errorReason());
        }
    }

    public void handleTimeout(String taskId, String timeoutType) {
        log.warn("[AlarmService] task timeout alarm | taskId={}, timeoutType={}",
                taskId, timeoutType);
    }

    public void raiseAlarm(String alarmType, String taskId, String deviceId, String errorMessage) {
        log.warn("[AlarmService] alarm raised | type={}, taskId={}, deviceId={}, message={}",
                alarmType, taskId, deviceId, errorMessage);
    }
}
