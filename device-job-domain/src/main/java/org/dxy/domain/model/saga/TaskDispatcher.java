package org.dxy.domain.model.saga;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.TaskType;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class TaskDispatcher {

    private final BurnSaga burnSaga;
    private final ScanSaga scanSaga;
    private final MigrateSaga migrateSaga;

    public void dispatch(Task task) {
        TaskId taskId = task.getTaskId();
        TaskType taskType = task.getTaskType();

        log.info("[TaskDispatcher] dispatch | taskId={}, taskType={}", taskId.value(), taskType);

        switch (taskType) {
            case BURN -> burnSaga.start(task);
            case SCAN -> scanSaga.start(task);
            case MIGRATE -> migrateSaga.start(task);
            default -> throw new IllegalArgumentException("Unsupported task type: " + taskType);
        }
    }

    public void handleEvent(DomainEvent event, Task task) {
        TaskType taskType = task.getTaskType();

        log.info("[TaskDispatcher] handleEvent | taskId={}, eventType={}",
                task.getTaskId().value(), event.getClass().getSimpleName());

        switch (taskType) {
            case BURN -> burnSaga.handleEvent(event, task);
            case SCAN -> scanSaga.handleEvent(event, task);
            case MIGRATE -> migrateSaga.handleEvent(event, task);
            default -> throw new IllegalArgumentException("Unsupported task type: " + taskType);
        }
    }
}
