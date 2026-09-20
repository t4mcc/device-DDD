package org.dxy.domain.model.compensation;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.id.TaskId;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class TaskTimeout {

    private final AlarmService alarmService;
    private final Map<TaskId, Long> taskStartTimes = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler = java.util.concurrent.Executors.newScheduledThreadPool(1);

    public void startTimeout(TaskId taskId, long timeoutSeconds) {
        taskStartTimes.put(taskId, System.currentTimeMillis());
        scheduler.schedule(() -> checkTimeout(taskId, timeoutSeconds), timeoutSeconds, TimeUnit.SECONDS);
    }

    private void checkTimeout(TaskId taskId, long timeoutSeconds) {
        Long startTime = taskStartTimes.get(taskId);
        if (startTime == null) return;

        long elapsed = System.currentTimeMillis() - startTime;
        if (elapsed > timeoutSeconds * 1000) {
            log.warn("[TaskTimeout] 任务超时 | taskId={}, elapsed={}ms", taskId.value(), elapsed);
            alarmService.handleTimeout(String.valueOf(taskId.value()), "TASK_TIMEOUT");
            taskStartTimes.remove(taskId);
        }
    }

    public void stopTimeout(TaskId taskId) {
        taskStartTimes.remove(taskId);
    }
}