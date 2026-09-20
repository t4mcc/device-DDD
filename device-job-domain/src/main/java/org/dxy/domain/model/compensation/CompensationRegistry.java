package org.dxy.domain.model.compensation;

import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.type.constant.TaskStep;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.Map;

@Slf4j
@Component
public class CompensationRegistry {

    private final Map<TaskStep, Compensation> compensations = new EnumMap<>(TaskStep.class);

    public void registerCompensation(TaskStep step, Compensation compensation) {
        compensations.put(step, compensation);
    }

    public void compensate(Task task, TaskStep failedStep) {
        Compensation compensation = compensations.get(failedStep);
        if (compensation != null) {
            log.info("[CompensationRegistry] 执行补偿 | taskId={}, step={}", 
                    task.getTaskId().value(), failedStep);
            compensation.compensate(task);
        } else {
            log.warn("[CompensationRegistry] 没有注册补偿 | taskId={}, step={}", 
                    task.getTaskId().value(), failedStep);
        }
    }
}