package org.dxy.domain.model.compensation;

import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.aggregate.Task;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class RetryPolicy {

    public boolean canRetry(Task task) {
        return task.canRetry();
    }

    public void retry(Task task) {
        if (canRetry(task)) {
            log.info("[RetryPolicy] 重试任务 | taskId={}, retryCount={}", 
                    task.getTaskId().value(), task.getRetryCount());
            task.retry();
        } else {
            log.warn("[RetryPolicy] 无法重试 | taskId={}, state={}, retryCount={}", 
                    task.getTaskId().value(), task.getState(), task.getRetryCount());
        }
    }
}