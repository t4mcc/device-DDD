package org.dxy.domain.model.saga;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
    private final MoveSaga moveSaga;

    public void dispatch(Task task) {
        TaskId taskId = task.getTaskId();
        TaskType taskType = task.getTaskType();
        log.info("[TaskDispatcher] dispatch | taskId={}, taskType={}", taskId.value(), taskType);

        switch (taskType) {
            case BURN -> burnSaga.start(task);
            case SCAN -> scanSaga.start(task);
            case MIGRATE -> migrateSaga.start(task);
            case MOVE -> moveSaga.start(task);
        }
    }
}
